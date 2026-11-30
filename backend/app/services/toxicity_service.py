"""Conservative starter moderation service.

This is a transparent lexical baseline, not a trained toxicity model. Replace or
augment it with an evaluated classifier before production use.
"""
import re
from typing import Any

# Keep phrase lists small and conservative. A match is a review signal, not proof
# that the speaker intended harm; context and human review matter.
HIGH_SEVERITY_TERMS = (
    "kill you", "i will hurt you", "i'm going to hurt you", "death threat",
)
INSULT_TERMS = (
    "idiot", "stupid", "useless", "moron", "asshole", "bitch", "shut up",
)


def _contains_term(message: str, term: str) -> bool:
    pattern = r"(?<!\w)" + re.escape(term) + r"(?!\w)"
    return re.search(pattern, message, flags=re.IGNORECASE) is not None


def analyze_message(message: str) -> dict[str, Any]:
    normalized = " ".join(message.split())
    high = [term for term in HIGH_SEVERITY_TERMS if _contains_term(normalized, term)]
    insults = [term for term in INSULT_TERMS if _contains_term(normalized, term)]

    if high:
        severity, category, flagged, confidence = "high", "potential_threat", True, 0.90
    elif insults:
        severity, category, flagged, confidence = "medium", "insult_or_abuse", True, 0.75
    else:
        severity, category, flagged, confidence = "low", "none_detected", False, 0.0

    return {
        "flagged": flagged,
        "severity": severity,
        "category": category,
        "confidence": confidence,
        "matched_terms": sorted(set(high + insults)),
        "model": "lexical-baseline-v1",
        "disclaimer": "Starter rule-based screening only; not a context-aware ML toxicity classifier.",
    }
