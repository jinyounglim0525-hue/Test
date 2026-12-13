from .base import VideoProvider
from .mock import MockProvider
from .seedance import SeedanceProvider

PROVIDERS = {"mock": MockProvider, "seedance": SeedanceProvider}


def get_provider(name):
    if name not in PROVIDERS:
        raise SystemExit(f"provider '{name}' 없음. 사용 가능: {', '.join(PROVIDERS)}")
    return PROVIDERS[name]()
