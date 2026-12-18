"""Aggregator router for API v1 endpoints."""

from fastapi import APIRouter

from app.api.v1.crop_recommendation import router as crop_recommendation_router
from app.api.v1.info import router as info_router
from app.api.v1.rice_disease import router as rice_disease_router

api_v1_router = APIRouter()
api_v1_router.include_router(info_router)
api_v1_router.include_router(crop_recommendation_router)
api_v1_router.include_router(rice_disease_router)
