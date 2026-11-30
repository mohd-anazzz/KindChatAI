
"""Gemini-backed contextual rephrasing with retry handling and diagnostic logging."""

import logging
import time

import requests

from app.core.config import settings

logger = logging.getLogger(__name__)

VALID_TONES = {
    "polite",
    "professional",
    "friendly",
    "empathetic",
    "neutral",
    "assertive",
    "concise",
}

RETRYABLE_STATUS_CODES = {429, 500, 502, 503, 504}
MAX_ATTEMPTS = 3


class RephraseConfigurationError(RuntimeError):
    pass


class RephraseProviderError(RuntimeError):
    pass


def rephrase_message(message: str, tone: str, count: int = 3) -> list[str]:

    if not settings.gemini_api_key:
        raise RephraseConfigurationError(
            "GEMINI_API_KEY is not configured."
        )

    if tone not in VALID_TONES:
        raise ValueError("Unsupported rephrasing tone.")

    prompt = f"""You are KindChat AI, a respectful communication writing assistant.

Rewrite the user's message in the requested tone while preserving its intended meaning.

Do not add facts, threats, promises, or details that were not in the original.

If the original contains a threat, do not make it more persuasive;
turn it into a safe boundary-setting message.

Return exactly {count} distinct alternatives, one per line,
without numbering or quotation marks.

Tone: {tone}

Original message: {message}"""

    url = (
        "https://generativelanguage.googleapis.com/v1beta/models/"
        f"{settings.gemini_model}:generateContent"
    )

    request_body = {
        "contents": [
            {
                "parts": [
                    {"text": prompt}
                ]
            }
        ],
        "generationConfig": {
            "temperature": 0.7,
            "maxOutputTokens": 500
        }
    }

    response = None

    # Retry temporary provider and network failures.
    for attempt in range(1, MAX_ATTEMPTS + 1):

        try:
            response = requests.post(
                url,
                params={"key": settings.gemini_api_key},
                json=request_body,
                timeout=settings.gemini_timeout_seconds
            )

        except requests.Timeout as exc:
            logger.exception(
                "Gemini request timed out. Attempt %s/%s.",
                attempt,
                MAX_ATTEMPTS
            )
            raise RephraseProviderError(
                "Gemini request timed out."
            ) from exc

        except requests.RequestException as exc:
            logger.warning(
                "Gemini network error. Attempt %s/%s: %s",
                attempt,
                MAX_ATTEMPTS,
                type(exc).__name__
            )

            if attempt == MAX_ATTEMPTS:
                raise RephraseProviderError(
                    "Gemini network request failed after retries."
                ) from exc

            wait_seconds = 2 ** (attempt - 1)
            logger.info("Retrying Gemini in %s seconds.", wait_seconds)
            time.sleep(wait_seconds)
            continue

        if response.status_code in RETRYABLE_STATUS_CODES:

            try:
                error_data = response.json().get("error", {})
                error_code = error_data.get("status", "UNKNOWN")
                error_message = error_data.get(
                    "message",
                    "No provider error message supplied."
                )
            except ValueError:
                error_code = "UNKNOWN"
                error_message = "Non-JSON provider error response."

            logger.warning(
                "Gemini temporary HTTP error | status=%s | code=%s | "
                "attempt=%s/%s | message=%s",
                response.status_code,
                error_code,
                attempt,
                MAX_ATTEMPTS,
                error_message
            )

            if attempt == MAX_ATTEMPTS:
                raise RephraseProviderError(
                    f"Gemini is temporarily unavailable "
                    f"(HTTP {response.status_code})."
                )

            wait_seconds = 2 ** (attempt - 1)
            logger.info("Retrying Gemini in %s seconds.", wait_seconds)
            time.sleep(wait_seconds)
            continue

        if not response.ok:

            try:
                error_data = response.json().get("error", {})
                error_code = error_data.get("status", "UNKNOWN")
                error_message = error_data.get(
                    "message",
                    "No provider error message supplied."
                )
            except ValueError:
                error_code = "UNKNOWN"
                error_message = "Non-JSON provider error response."

            logger.error(
                "Gemini HTTP error | status=%s | code=%s | message=%s",
                response.status_code,
                error_code,
                error_message
            )

            raise RephraseProviderError(
                f"Gemini HTTP {response.status_code}: {error_code}"
            )

        # Successful HTTP response: stop retrying.
        break

    if response is None or not response.ok:
        raise RephraseProviderError(
            "Gemini did not return a successful response."
        )

    try:
        payload = response.json()

        candidates = payload.get("candidates", [])

        if not candidates:
            logger.error(
                "Gemini returned no candidates. Prompt feedback: %s",
                payload.get("promptFeedback", {})
            )
            raise RephraseProviderError(
                "Gemini returned no generated alternatives."
            )

        parts = candidates[0].get(
            "content", {}
        ).get("parts", [])

        generated_text = "\n".join(
            part.get("text", "")
            for part in parts
            if part.get("text")
        )

        alternatives = [
            line.strip().lstrip("-•0123456789. ").strip()
            for line in generated_text.splitlines()
        ]

        alternatives = [
            line for line in alternatives if line
        ]

        if not alternatives:
            logger.error("Gemini returned an empty text response.")
            raise RephraseProviderError(
                "Gemini returned no usable alternatives."
            )

        logger.info(
            "Gemini rephrasing successful. Model=%s, alternatives=%s",
            settings.gemini_model,
            len(alternatives[:count])
        )

        return alternatives[:count]

    except RephraseProviderError:
        raise

    except (KeyError, IndexError, TypeError, ValueError) as exc:
        logger.exception("Unexpected Gemini response format.")

        raise RephraseProviderError(
            "Gemini returned an unexpected response."
        ) from exc
