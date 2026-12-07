from datetime import datetime
from decimal import Decimal
from uuid import UUID, uuid4
from sqlalchemy import CheckConstraint, DateTime, ForeignKey, Integer, Numeric, String, UniqueConstraint, Uuid, func
from sqlalchemy.orm import Mapped, mapped_column, relationship
from .db import Base

class Order(Base):
    __tablename__ = 'orders'
    __table_args__ = (CheckConstraint('total > 0'), CheckConstraint("estado IN ('REGISTRADO')"))
    id: Mapped[UUID] = mapped_column(Uuid, primary_key=True, default=uuid4)
    user_id: Mapped[UUID] = mapped_column(Uuid, index=True, nullable=False)
    fecha_pedido: Mapped[datetime] = mapped_column(DateTime(timezone=True), server_default=func.now())
    estado: Mapped[str] = mapped_column(String(20), default='REGISTRADO')
    total: Mapped[Decimal] = mapped_column(Numeric(20, 2), nullable=False)
    detalles: Mapped[list['OrderDetail']] = relationship(back_populates='order', cascade='all, delete-orphan', lazy='selectin')

class OrderDetail(Base):
    __tablename__ = 'order_details'
    __table_args__ = (CheckConstraint('cantidad > 0 AND cantidad <= 10000'), CheckConstraint('precio_unitario > 0'),
                      CheckConstraint('subtotal = cantidad * precio_unitario'), UniqueConstraint('order_id', 'product_id'))
    id: Mapped[UUID] = mapped_column(Uuid, primary_key=True, default=uuid4)
    order_id: Mapped[UUID] = mapped_column(ForeignKey('orders.id', ondelete='CASCADE'), index=True)
    product_id: Mapped[UUID] = mapped_column(Uuid, nullable=False)
    cantidad: Mapped[int] = mapped_column(Integer)
    precio_unitario: Mapped[Decimal] = mapped_column(Numeric(10, 2))
    subtotal: Mapped[Decimal] = mapped_column(Numeric(20, 2))
    order: Mapped[Order] = relationship(back_populates='detalles')
