# Copyright (c) 2026 M.I.N. Luha. All Rights Reserved.
# Portfolio review and evaluation only; no reuse or redistribution permitted.

import hashlib
import json
import sys
from cryptography.exceptions import InvalidSignature
from cryptography.hazmat.primitives.asymmetric.ed25519 import Ed25519PrivateKey


def canonical_bytes(manifest: dict) -> bytes:
    return json.dumps(manifest, sort_keys=True, separators=(",", ":")).encode()


def verify_release_gate(pub_key, content: bytes, manifest: dict, signature: bytes) -> bool:
    if hashlib.sha256(content).hexdigest() != manifest.get("sha256"):
        print("BLOCKED: Content hash mismatch (asset modified after signing).")
        return False
    try:
        pub_key.verify(signature, canonical_bytes(manifest))
    except InvalidSignature:
        print("BLOCKED: Invalid Ed25519 signature (manifest tampered).")
        return False
    if manifest.get("ai_generated") and not manifest.get("disclosure_label"):
        print("BLOCKED: Missing mandatory AI transparency disclosure.")
        return False
    print("PASS: Provenance, integrity & disclosure checks verified.")
    return True


if __name__ == "__main__":
    priv = Ed25519PrivateKey.generate()
    pub = priv.public_key()

    message = b"AI-assisted welcome message for LuxeVista Resort guests."
    manifest = {
        "asset_id": "lv-promo-001",
        "ai_generated": True,
        "disclosure_label": "AI-assisted content (EU AI Act Art. 50 style)",
        "consent_verified": True,
        "sha256": hashlib.sha256(message).hexdigest(),
    }
    sig = priv.sign(canonical_bytes(manifest))

    assert verify_release_gate(pub, message, manifest, sig) is True
    # Simulate removing the AI disclosure flag without re-signing
    tampered = dict(manifest, ai_generated=False)
    assert verify_release_gate(pub, message, tampered, sig) is False
    sys.exit(0)