
from flask import Blueprint, jsonify, request

from app.core.config import settings
from app.core.validation import (
    get_json_object,
    validate_message,
    validate_choice,
    validate_integer,
)
from app.core.limiter import limiter

from app.services.analytics_service import (
    get_summary,
    record_event,
    reset_analytics,
)

from app.services.rephrase_service import (
    VALID_TONES,
    RephraseConfigurationError,
    RephraseProviderError,
    rephrase_message,
)

from app.services.toxicity_service import analyze_message

from app.services.image_analysis_service import (
    analyze_image,
    ImageAnalysisConfigurationError,
    ImageAnalysisProviderError,
    MAX_IMAGE_SIZE,
    ALLOWED_IMAGE_TYPES,
)

from app.services.audio_transcription_service import (
    transcribe_audio,
    AudioTranscriptionConfigurationError,
    AudioTranscriptionProviderError,
    MAX_AUDIO_SIZE,
    ALLOWED_AUDIO_TYPES,
)


api = Blueprint("api", __name__)


# ==========================================
# HEALTH CHECK
# ==========================================

@api.get("/health")
def health():

    return jsonify({
        "success": True,
        "status": "healthy",
        "service": "kindchat-backend",
        "api_version": "v1",
    })


# ==========================================
# TOXICITY ANALYSIS
# ==========================================

@api.post("/moderation/analyze")
@limiter.limit("30 per minute")
def analyze():

    body = get_json_object()

    message = validate_message(
        body,
        settings.max_message_length
    )

    conversation_type = validate_choice(
        body.get("conversation_type", "private"),
        "conversation_type",
        {"private", "group", "community"},
    )

    result = analyze_message(message)

    record_event(result, conversation_type)

    return jsonify({
        "success": True,
        "analysis": result
    })


# ==========================================
# AI REPHRASING
# ==========================================

@api.post("/ai/rephrase")
@limiter.limit("10 per minute")
def rephrase():

    body = get_json_object()

    message = validate_message(
        body,
        settings.max_message_length
    )

    tone = validate_choice(
        body.get("tone", "polite"),
        "tone",
        VALID_TONES
    )

    count = validate_integer(
        body.get("count", 3),
        "count",
        1,
        5
    )

    try:

        alternatives = rephrase_message(
            message,
            tone,
            count
        )

        return jsonify({
            "success": True,
            "tone": tone,
            "alternatives": alternatives,
            "provider": "gemini",
        })

    except RephraseConfigurationError:

        return jsonify({
            "success": False,
            "code": "AI_NOT_CONFIGURED",
            "message": "AI rephrasing is not configured.",
        }), 503

    except RephraseProviderError:

        return jsonify({
            "success": False,
            "code": "AI_PROVIDER_ERROR",
            "message": "The AI rephrasing service is temporarily unavailable.",
        }), 502


# ==========================================
# ANALYTICS SUMMARY
# ==========================================

@api.get("/analytics/summary")
@limiter.limit("60 per minute")
def analytics_summary():

    summary = get_summary()

    return jsonify({
        "success": True,
        "summary": summary
    })


# ==========================================
# RESET ANALYTICS
# ==========================================

@api.post("/analytics/reset")
@limiter.limit("3 per hour")
def reset_analytics_dashboard():

    # SECURITY:
    # Do not expose this operation publicly.
    # Add verified Firebase administrator-token
    # authorization before enabling this route.

    return jsonify({
        "success": False,
        "code": "ADMIN_AUTH_REQUIRED",
        "message": "Administrator authorization is required.",
    }), 403


# ==========================================
# AI IMAGE ANALYSIS
# ==========================================

@api.post("/image/analyze")
@limiter.limit("10 per minute")
def analyze_uploaded_image():

    if "image" not in request.files:

        return jsonify({
            "success": False,
            "code": "IMAGE_MISSING",
            "message": "No image file was uploaded.",
        }), 400

    image_file = request.files["image"]

    if not image_file.filename:

        return jsonify({
            "success": False,
            "code": "INVALID_FILENAME",
            "message": "Please select an image.",
        }), 400

    mime_type = image_file.mimetype

    if mime_type not in ALLOWED_IMAGE_TYPES:

        return jsonify({
            "success": False,
            "code": "UNSUPPORTED_IMAGE_FORMAT",
            "message": "Unsupported image format.",
        }), 415

    image_bytes = image_file.stream.read(
        MAX_IMAGE_SIZE + 1
    )

    if len(image_bytes) > MAX_IMAGE_SIZE:

        return jsonify({
            "success": False,
            "code": "IMAGE_TOO_LARGE",
            "message": "Image must not exceed 8 MB.",
        }), 413

    try:

        result = analyze_image(
            image_bytes,
            mime_type
        )

        return jsonify({
            "success": True,
            "analysis": result,
            "provider": "gemini",
        }), 200

    except ImageAnalysisConfigurationError:

        return jsonify({
            "success": False,
            "code": "AI_NOT_CONFIGURED",
            "message": "Image analysis is not configured.",
        }), 503

    except ImageAnalysisProviderError:

        return jsonify({
            "success": False,
            "code": "AI_PROVIDER_ERROR",
            "message": "Image analysis service is temporarily unavailable.",
        }), 502

    except ValueError as exc:

        return jsonify({
            "success": False,
            "code": "INVALID_IMAGE",
            "message": str(exc),
        }), 400


# ==========================================
# AI AUDIO TRANSCRIPTION
# ==========================================

@api.post("/audio/transcribe")
@limiter.limit("10 per minute")
def transcribe_uploaded_audio():

    if "audio" not in request.files:

        return jsonify({
            "success": False,
            "code": "AUDIO_MISSING",
            "message": "No audio file was uploaded.",
        }), 400

    audio_file = request.files["audio"]

    if not audio_file.filename:

        return jsonify({
            "success": False,
            "code": "INVALID_FILENAME",
            "message": "Please select an audio file.",
        }), 400

    mime_type = audio_file.mimetype

    if mime_type not in ALLOWED_AUDIO_TYPES:

        return jsonify({
            "success": False,
            "code": "UNSUPPORTED_AUDIO_FORMAT",
            "message": "Unsupported audio format.",
        }), 415

    audio_bytes = audio_file.stream.read(
        MAX_AUDIO_SIZE + 1
    )

    if len(audio_bytes) > MAX_AUDIO_SIZE:

        return jsonify({
            "success": False,
            "code": "AUDIO_TOO_LARGE",
            "message": "Audio must not exceed 8 MB.",
        }), 413

    try:

        transcript = transcribe_audio(
            audio_bytes,
            mime_type
        )

        if not transcript:

            return jsonify({
                "success": False,
                "code": "EMPTY_TRANSCRIPTION",
                "message": "No understandable speech was detected.",
            }), 422

        return jsonify({
            "success": True,
            "transcript": transcript,
            "provider": "gemini",
        }), 200

    except AudioTranscriptionConfigurationError:

        return jsonify({
            "success": False,
            "code": "AI_NOT_CONFIGURED",
            "message": "Audio transcription is not configured.",
        }), 503

    except AudioTranscriptionProviderError:

        return jsonify({
            "success": False,
            "code": "AI_PROVIDER_ERROR",
            "message": "Audio transcription service is temporarily unavailable.",
        }), 502

    except ValueError as exc:

        return jsonify({
            "success": False,
            "code": "INVALID_AUDIO",
            "message": str(exc),
        }), 400
