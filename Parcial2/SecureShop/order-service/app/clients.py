import os
from uuid import UUID
import httpx
from fastapi import HTTPException
from pydantic import ValidationError
from .schemas import ProductInfo, UserIdentity

async def get_remote(client, url, token, schema):
    try:
        response = await client.get(url, headers={'Authorization': f'Bearer {token}'})
    except httpx.RequestError:
        raise HTTPException(503, 'Microservicio temporalmente no disponible')
    if response.status_code == 401:
        raise HTTPException(401, 'Token inválido o expirado', headers={'WWW-Authenticate': 'Bearer'})
    if response.status_code == 403:
        raise HTTPException(403, 'Acceso denegado')
    if response.status_code == 404 and schema is ProductInfo:
        raise HTTPException(404, 'Producto no encontrado')
    if response.status_code == 429 or response.status_code >= 500:
        raise HTTPException(503, 'Microservicio temporalmente no disponible')
    if response.status_code != 200:
        raise HTTPException(502, 'Respuesta inesperada del microservicio')
    try:
        return schema.model_validate(response.json())
    except (ValueError, ValidationError):
        raise HTTPException(502, 'Respuesta inválida del microservicio')

async def authenticate(client, token):
    base = os.getenv('USER_SERVICE_URL', 'http://127.0.0.1:3001').rstrip('/')
    user = await get_remote(client, base + '/api/v1/auth/me', token, UserIdentity)
    user.roles = [r.strip().upper() for r in user.roles]
    if not set(user.roles).intersection({'ADMIN', 'OPERADOR', 'CLIENTE'}):
        raise HTTPException(403, 'Rol no autorizado')
    return user

async def product(client, token, product_id: UUID):
    base = os.getenv('PRODUCT_SERVICE_URL', 'http://127.0.0.1:8000').rstrip('/')
    result = await get_remote(client, f'{base}/api/v1/products/{product_id}', token, ProductInfo)
    if result.id != product_id:
        raise HTTPException(502, 'Identificador de producto inconsistente')
    return result
