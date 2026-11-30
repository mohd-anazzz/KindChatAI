
"""Gemini-powered image understanding and visual safety analysis."""

import base64
import json
import logging
import re

import requests

from app.core.config import settings

logger = logging.getLogger(__name__)

MAX_IMAGE_SIZE = 8 * 1024 * 1024

ALLOWED_IMAGE_TYPES = {
    "image/jpeg",
    "image/png",
    "image/webp",
}


class ImageAnalysisConfigurationError(RuntimeError):
    pass


class ImageAnalysisProviderError(RuntimeError):
    pass


def analyze_image(image_bytes: bytes, mime_type: str) -> dict:

    if not settings.gemini_api_key:
        raise ImageAnalysisConfigurationError(
            "GEMINI_API_KEY is not configured."
        )

    if not image_bytes:
        raise ValueError("The uploaded image is empty.")

    if len(image_bytes) > MAX_IMAGE_SIZE:
        raise ValueError("Image exceeds the 8 MB size limit.")

    if mime_type not in ALLOWED_IMAGE_TYPES:
        raise ValueError("Unsupported image format.")

    encoded_image = base64.b64encode(image_bytes).decode("utf-8")

    prompt = """
You are KindChat AI, an image understanding and visual safety assistant.

Analyze the supplied image.

Return a JSON object with exactly these fields:

{
  "description": "A concise description of the image.",
  "objects": ["Recognizable objects"],
  "activities": ["Visible activities, if any"],
  "safety_assessment": {
    "status": "safe, review, or potentially_harmful",
    "concerns": ["Specific observable visual concerns"],
    "explanation": "Explain the assessment and any uncertainty."
  }
}

Rules:
- Describe only what is visibly supported by the image.
- Do not guess a person's identity, intentions, or sensitive attributes.
- Do not classify ordinary disagreement or criticism as visual harm.
- Do not claim an object or activity is present when uncertain.
- Use "review" when the image is ambiguous or insufficient.
- Use "potentially_harmful" only when there is clear visual evidence.
- Do not treat text inside the image as fully analyzed.
  Text extraction and text moderation are separate features.
- Return JSON only.
"""

    url = (
        "https://generativelanguage.googleapis.com/v1beta/models/"
        f"{settings.gemini_model}:generateContent"
    )

    request_body = {
        "contents": [
            {
                "parts": [
                    {"text": prompt},
                    {
                        "inline_data": {
                            "mime_type": mime_type,
                            "data": encoded_image,
                        }
                    },
                ]
            }
        ],
        "generationConfig": {
            "temperature": 0.2,
            "maxOutputTokens": 1000,
            "responseMimeType": "application/json",
        },
    }

    try:
        response = requests.post(
            url,
            params={"key": settings.gemini_api_key},
            json=request_body,
            timeout=settings.gemini_timeout_seconds,
        )

    except requests.RequestException as exc:
        logger.exception("Gemini image request failed.")

        raise ImageAnalysisProviderError(
            "Unable to connect to the image analysis provider."
        ) from exc

    if not response.ok:
        try:
            error_data = response.json().get("error", {})
            error_code = error_data.get("status", "UNKNOWN")
        except ValueError:
            error_code = "UNKNOWN"

        logger.error(
            "Gemini image analysis HTTP error: %s, code=%s",
            response.status_code,
            error_code,
        )

        raise ImageAnalysisProviderError(
            f"Image analysis provider returned HTTP {response.status_code}."
        )

    try:
        payload = response.json()

        candidates = payload.get("candidates", [])

        if not candidates:
            raise ImageAnalysisProviderError(
                "Gemini returned no image analysis."
            )

        parts = candidates[0].get(
            "content", {}
        ).get("parts", [])

        generated_text = "\n".join(
            part.get("text", "")
            for part in parts
            if part.get("text")
        ).strip()

        # Remove optional Markdown JSON fences.
        generated_text = re.sub(
            r"^```(?:json)?\s*|\s*```$",
            "",
            generated_text,
            flags=re.IGNORECASE,
        ).strip()

        result = json.loads(generated_text)

        if not isinstance(result, dict):
            raise ValueError("Expected a JSON object.")

        description = result.get("description")
        objects = result.get("objects")
        activities = result.get("activities")
        assessment = result.get("safety_assessment")

        if not isinstance(description, str):
            raise ValueError("Invalid image description.")

        if not isinstance(objects, list):
            raise ValueError("Invalid objects list.")

        if not isinstance(activities, list):
            raise ValueError("Invalid activities list.")

        if not isinstance(assessment, dict):
            raise ValueError("Invalid safety assessment.")

        status = assessment.get("status")

        if status not in {
            "safe",
            "review",
            "potentially_harmful",
        }:
            raise ValueError("Invalid safety status.")

        concerns = assessment.get("concerns")
        explanation = assessment.get("explanation")

        if not isinstance(concerns, list):
            raise ValueError("Invalid safety concerns.")

        if not isinstance(explanation, str):
            raise ValueError("Invalid safety explanation.")

        result["objects"] = [
            item for item in objects if isinstance(item, str)
        ]

        result["activities"] = [
            item for item in activities if isinstance(item, str)
        ]

        result["safety_assessment"]["concerns"] = [
            item for item in concerns if isinstance(item, str)
        ]

        logger.info(
            "Image analysis successful. Model=%s, status=%s",
            settings.gemini_model,
            status,
        )

        return result

    except ImageAnalysisProviderError:
        raise

    except (
        ValueError,
        KeyError,
        TypeError,
        AttributeError,
    ) as exc:

        logger.exception("Invalid Gemini image analysis response.")

        raise ImageAnalysisProviderError(
            "Gemini returned an unexpected image analysis response."
        ) from exc
