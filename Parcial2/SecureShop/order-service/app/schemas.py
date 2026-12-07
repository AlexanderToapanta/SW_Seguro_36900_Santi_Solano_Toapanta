from datetime import datetime
from decimal import Decimal
from uuid import UUID
from pydantic import BaseModel, ConfigDict, Field, model_validator

class OrderItem(BaseModel):
    model_config = ConfigDict(extra='forbid')
    product_id: UUID
    cantidad: int = Field(strict=True, gt=0, le=10000)

class OrderCreate(BaseModel):
    model_config = ConfigDict(extra='forbid')
    detalles: list[OrderItem] = Field(min_length=1, max_length=20)

    @model_validator(mode='after')
    def unique_products(self):
        if len({d.product_id for d in self.detalles}) != len(self.detalles):
            raise ValueError('No se admiten productos duplicados; agrupe las cantidades')
        return self

class UserIdentity(BaseModel):
    userId: UUID
    roles: list[str]

class ProductInfo(BaseModel):
    id: UUID
    precio_venta: Decimal = Field(gt=0, max_digits=10, decimal_places=2)
    stock: int = Field(ge=0)
    estado: bool
    fecha_eliminacion: datetime | None = None

class DetailRead(BaseModel):
    model_config = ConfigDict(from_attributes=True)
    id: UUID
    product_id: UUID
    cantidad: int
    precio_unitario: Decimal
    subtotal: Decimal

class OrderRead(BaseModel):
    model_config = ConfigDict(from_attributes=True)
    id: UUID
    user_id: UUID
    fecha_pedido: datetime
    estado: str
    total: Decimal
    detalles: list[DetailRead]
