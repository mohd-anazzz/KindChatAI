# KindChat AI — Architecture (planned)

## Product scope

KindChat AI is a multi-user messaging product supporting:

- Private one-to-one conversations
- Group conversations with multiple members
- Communities containing multiple groups/channels
- Phone-number registration and OTP verification
- AI-assisted moderation and contextual message rewriting
- User-facing communication insights and aggregate admin analytics

## Logical architecture

```mermaid
flowchart TD
    A[Android Java App] --> B[Firebase Phone Auth]
    A --> C[Firestore Chat Data]
    A --> D[Flask REST API]
    D --> E[Toxicity Screening Service]
    D --> F[LLM Rephrase Service]
    D --> G[Analytics Store]
    E --> G
```

## Message lifecycle (target)

1. User composes a message in a private, group, or community conversation.
2. Android obtains a Firebase ID token and sends the message context to the backend.
3. Backend verifies identity and checks conversation membership/permissions.
4. Moderation service returns category, severity, and calibrated confidence.
5. For ordinary harmful-tone signals, the sender can request AI rewrites in a selected tone.
6. High-risk content follows the configured safety policy and moderator escalation path.
7. Only after the applicable policy checks does the app publish the message to Firestore.
8. Analytics store aggregate events without retaining message text by default.

## Important design constraints

- Phone numbers are identity/contact-discovery data and must not be exposed in public profile documents.
- User identity must come from verified Firebase ID tokens, never a client-supplied username or user ID.
- Group and community membership must be checked server-side before moderation or message actions.
- AI output is a suggestion; the client must show the proposed text and let the user review it.
- Model confidence must be calibrated against a representative evaluation set before being shown as a probability.
- The Phase 1 lexical detector is only a development baseline and is not production moderation.
