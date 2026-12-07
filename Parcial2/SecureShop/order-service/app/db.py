import os
from dotenv import load_dotenv
from sqlalchemy import create_engine, URL
from sqlalchemy.orm import DeclarativeBase, sessionmaker

load_dotenv()

class Base(DeclarativeBase):
    pass


def make_engine():
    password = os.getenv('DB_PASSWORD')
    if not password:
        raise RuntimeError('Configure DB_PASSWORD en .env')
    url = URL.create('postgresql+psycopg', username=os.getenv('DB_USER', 'order_user'),
                     password=password, host=os.getenv('DB_HOST', '127.0.0.1'),
                     port=int(os.getenv('DB_PORT', '5434')), database=os.getenv('DB_NAME', 'order_db'))
    return create_engine(url, pool_pre_ping=True, pool_size=5, max_overflow=5,
                         connect_args={'connect_timeout': 5})
