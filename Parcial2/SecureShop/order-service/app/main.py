from contextlib import asynccontextmanager
from decimal import Decimal
from uuid import UUID
import logging
import httpx
from fastapi import Depends, FastAPI, HTTPException, Query, Request
from fastapi.security import HTTPBearer, HTTPAuthorizationCredentials
from sqlalchemy import select, text
from sqlalchemy.exc import SQLAlchemyError
from sqlalchemy.orm import sessionmaker
from starlette.concurrency import run_in_threadpool
from .db import Base, make_engine
from .models import Order, OrderDetail
from .schemas import OrderCreate, OrderRead
from .clients import authenticate, product

log = logging.getLogger('orders')
bearer = HTTPBearer(auto_error=False)

@asynccontextmanager
async def lifespan(app):
    engine = make_engine()
    try:
        Base.metadata.create_all(engine)
        app.state.sessions = sessionmaker(engine, expire_on_commit=False)
        async with httpx.AsyncClient(timeout=3.0, follow_redirects=False, trust_env=False,
                                     limits=httpx.Limits(max_connections=30)) as client:
            app.state.http = client
            yield
    finally:
        engine.dispose()

app = FastAPI(title='SecureShop - Order Service', lifespan=lifespan)

async def principal(request: Request, credentials: HTTPAuthorizationCredentials | None = Depends(bearer)):
    if not credentials or credentials.scheme.lower() != 'bearer':
        raise HTTPException(401, 'Se requiere JWT', headers={'WWW-Authenticate': 'Bearer'})
    return await authenticate(request.app.state.http, credentials.credentials), credentials.credentials


def save_order(sessions, user_id, details):
    try:
        with sessions.begin() as db:
            order = Order(user_id=user_id, total=sum((d.subtotal for d in details), Decimal('0.00')), detalles=details)
            db.add(order)
            db.flush()
            result = OrderRead.model_validate(order)
        return result
    except SQLAlchemyError:
        log.exception('Error al guardar pedido')
        raise HTTPException(503, 'No se pudo registrar el pedido')


def read_orders(sessions, user, order_id=None, page=1, limit=20):
    try:
        with sessions() as db:
            stmt = select(Order)
            # ADMIN y OPERADOR pueden consultar todos; CLIENTE solo los propios.
            if not set(user.roles).intersection({'ADMIN', 'OPERADOR'}):
                stmt = stmt.where(Order.user_id == user.userId)
            if order_id is not None:
                item = db.scalar(stmt.where(Order.id == order_id))
                if item is None:
                    raise HTTPException(404, 'Pedido no encontrado')
                return OrderRead.model_validate(item)
            stmt = stmt.order_by(Order.fecha_pedido.desc(), Order.id).offset((page-1)*limit).limit(limit)
            return [OrderRead.model_validate(o) for o in db.scalars(stmt)]
    except SQLAlchemyError:
        log.exception('Error al consultar pedidos')
        raise HTTPException(503, 'Base de datos no disponible')

@app.get('/health')
def health(request: Request):
    try:
        with request.app.state.sessions() as db:
            db.execute(text('SELECT 1'))
    except SQLAlchemyError:
        raise HTTPException(503, 'Base de datos no disponible')
    return {'status': 'ok', 'service': 'order-service'}

@app.post('/api/v1/orders', response_model=OrderRead, status_code=201)
async def create_order(payload: OrderCreate, request: Request, auth=Depends(principal)):
    user, token = auth
    if 'CLIENTE' not in user.roles:
        raise HTTPException(403, 'Solo el rol CLIENTE puede crear pedidos')
    details = []
    for item in payload.detalles:
        info = await product(request.app.state.http, token, item.product_id)
        if not info.estado or info.fecha_eliminacion is not None:
            raise HTTPException(409, 'Producto no disponible')
        if item.cantidad > info.stock:
            raise HTTPException(409, 'Stock insuficiente')
        details.append(OrderDetail(product_id=info.id, cantidad=item.cantidad,
                                   precio_unitario=info.precio_venta, subtotal=info.precio_venta*item.cantidad))
    return await run_in_threadpool(save_order, request.app.state.sessions, user.userId, details)

@app.get('/api/v1/orders', response_model=list[OrderRead])
async def list_orders(request: Request, page: int = Query(1, ge=1, le=10000), limit: int = Query(20, ge=1, le=100), auth=Depends(principal)):
    return await run_in_threadpool(read_orders, request.app.state.sessions, auth[0], None, page, limit)

@app.get('/api/v1/orders/{order_id}', response_model=OrderRead)
async def get_order(order_id: UUID, request: Request, auth=Depends(principal)):
    return await run_in_threadpool(read_orders, request.app.state.sessions, auth[0], order_id)
