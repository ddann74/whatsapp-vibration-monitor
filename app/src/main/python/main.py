"""
This module is initialized via Chaquopy when the app starts / the
notification listener connects. Group-name matching itself is decided
directly in Java (see WhatsAppNotificationListener.java) for reliability,
since that's the one check that must never silently fail. This file is
kept as a place to add extra logic later (e.g. per-sender filtering,
custom notification formatting) if you want it.
"""

DEFAULT_KEYWORDS = ["urgent", "important", "alert", "emergency", "asap"]


def is_important(text, keywords=None):
    """Optional helper: return True if any keyword appears in the given text.
    Not currently used by the group-chat matching flow, but left available."""
    if not text:
        return False
    kw_list = keywords if keywords else DEFAULT_KEYWORDS
    lowered = text.lower()
    return any(kw.lower() in lowered for kw in kw_list)
