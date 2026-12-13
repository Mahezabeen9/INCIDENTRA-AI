import os
import time
import requests
import threading
from datetime import datetime, timezone
from functools import wraps

AI_PROVIDER = os.getenv("AI_PROVIDER", "ollama").strip().lower()

OLLAMA_URL = os.getenv(
    "OLLAMA_URL",
    "http://localhost:11434/api/generate"
).strip()

OLLAMA_MODEL = os.getenv(
    "OLLAMA_MODEL",
    "qwen2.5:3b"
).strip()

GEMINI_API_KEY = os.getenv("GEMINI_API_KEY", "").strip()

GEMINI_MODEL = os.getenv(
    "GEMINI_MODEL",
    "gemini-3.5-flash-lite"
).strip()

GEMINI_URL = (
    f"https://generativelanguage.googleapis.com/v1beta/"
    f"models/{GEMINI_MODEL}:generateContent"
)

RETRYABLE_STATUS_CODES = {429, 500, 502, 503, 504}

# Track real generation outcomes without extra provider requests.
_provider_lock = threading.Lock()
_provider_state = {
    "success": None,
    "checked_at": None,
    "checked_monotonic": None,
    "error_type": None
}

PROVIDER_VERIFICATION_TTL = 900


def track_provider_result(function):

    @wraps(function)
    def wrapped(*args, **kwargs):

        try:
            result = function(*args, **kwargs)

        except Exception as error:
            with _provider_lock:
                _provider_state.update({
                    "success": False,
                    "checked_at": datetime.now(timezone.utc).isoformat(),
                    "checked_monotonic": time.monotonic(),
                    "error_type": type(error).__name__
                })
            raise

        with _provider_lock:
            _provider_state.update({
                "success": True,
                "checked_at": datetime.now(timezone.utc).isoformat(),
                "checked_monotonic": time.monotonic(),
                "error_type": None
            })

        return result

    return wrapped




MAX_PROVIDER_ATTEMPTS = 3
MAX_PROVIDER_BUDGET = 90.0
MAX_CONNECT_TIMEOUT = 5.0
MAX_READ_TIMEOUT = 30.0
MAX_RETRY_DELAY = 10.0


def post_with_retry(url, headers, payload, timeout, provider):

    budget = min(float(timeout), MAX_PROVIDER_BUDGET)

    if not 0 < budget <= MAX_PROVIDER_BUDGET:
        raise ValueError("Invalid provider timeout.")

    deadline = time.monotonic() + budget
    last_error = None

    for attempt in range(1, MAX_PROVIDER_ATTEMPTS + 1):

        remaining = deadline - time.monotonic()

        if remaining <= 0.1:
            break

        connect_timeout = min(MAX_CONNECT_TIMEOUT, remaining / 2)
        read_timeout = min(
            MAX_READ_TIMEOUT,
            remaining - connect_timeout
        )

        delay = min(2 ** attempt, MAX_RETRY_DELAY)

        try:
            response = requests.post(
                url,
                headers=headers,
                json=payload,
                timeout=(connect_timeout, read_timeout)
            )

        except requests.Timeout:
            last_error = requests.Timeout(
                f"{provider} request timed out."
            )

        except requests.ConnectionError:
            last_error = RuntimeError(
                f"{provider} connection failed."
            )

        else:
            status = response.status_code

            if 200 <= status < 300:
                return response

            if "user location is not supported" in response.text.lower():
                raise RuntimeError(
                    f"{provider}: User location is not supported."
                )

            last_error = RuntimeError(
                f"{provider} returned HTTP {status}"
            )

            if status not in RETRYABLE_STATUS_CODES:
                raise last_error

            retry_after = response.headers.get("Retry-After")

            if retry_after:
                try:
                    delay = max(
                        0.0,
                        min(float(retry_after), MAX_RETRY_DELAY)
                    )
                except ValueError:
                    pass

        if attempt == MAX_PROVIDER_ATTEMPTS:
            break

        remaining = deadline - time.monotonic()

        if remaining <= delay + 0.1:
            break

        print(
            f"{provider} temporary request failure. "
            f"Retrying in {delay} seconds "
            f"({attempt}/{MAX_PROVIDER_ATTEMPTS})."
        )

        time.sleep(delay)

    if last_error is not None:
        raise last_error

    raise requests.Timeout(
        f"{provider} retry budget exhausted."
    )


@track_provider_result
def generate_text(prompt, timeout=180, temperature=0.2, max_tokens=1200):

    if AI_PROVIDER == "ollama":

        response = post_with_retry(
            OLLAMA_URL,
            headers={"Content-Type": "application/json"},
            payload={
                "model": OLLAMA_MODEL,
                "prompt": prompt,
                "stream": False,
                "options": {
                    "temperature": temperature,
                    "num_predict": max_tokens
                }
            },
            timeout=timeout,
            provider="Ollama"
        )

        result = response.json()
        answer = result.get("response")

    elif AI_PROVIDER == "gemini":

        if not GEMINI_API_KEY:
            raise RuntimeError("GEMINI_API_KEY is not configured.")

        response = post_with_retry(
            GEMINI_URL,
            headers={
                "Content-Type": "application/json",
                "x-goog-api-key": GEMINI_API_KEY
            },
            payload={
                "contents": [
                    {
                        "parts": [{"text": prompt}]
                    }
                ],
                "generationConfig": {
                    "temperature": temperature,
                    "maxOutputTokens": max_tokens
                }
            },
            timeout=timeout,
            provider="Gemini"
        )

        result = response.json()

        answer = "\n".join(
            part.get("text", "")
            for part in result.get("candidates", [{}])[0]
                .get("content", {})
                .get("parts", [])
            if part.get("text")
        )

    else:
        raise RuntimeError(
            f"Unsupported AI_PROVIDER: {AI_PROVIDER}"
        )

    if not isinstance(answer, str) or not answer.strip():
        raise ValueError("AI provider returned an empty response.")

    return answer.strip()


def get_provider_status():

    if AI_PROVIDER == "gemini":
        configured = bool(GEMINI_API_KEY and GEMINI_MODEL)
        model = GEMINI_MODEL

    elif AI_PROVIDER == "ollama":
        configured = bool(
            OLLAMA_MODEL and
            OLLAMA_URL.startswith(("http://", "https://"))
        )
        model = OLLAMA_MODEL

    else:
        configured = False
        model = None

    with _provider_lock:
        state = dict(_provider_state)

    if not configured:
        status = "NOT_CONFIGURED"
        message = "AI provider configuration is incomplete."

    elif state["success"] is None:
        status = "CONFIGURED"
        message = "Provider configured. Generation not yet verified."

    elif state["success"] is False:
        status = "UNAVAILABLE"
        message = "The latest AI generation request failed."

    elif (
        time.monotonic() - state["checked_monotonic"]
        > PROVIDER_VERIFICATION_TTL
    ):
        status = "STALE"
        message = "Previous successful verification is outdated."

    else:
        status = "VERIFIED"
        message = "Recent AI generation completed successfully."

    return {
        "provider": AI_PROVIDER,
        "model": model,
        "configured": configured,
        "available": configured and status != "UNAVAILABLE",
        "verified": status == "VERIFIED",
        "status": status,
        "last_checked_at": state["checked_at"],
        "last_error_type": state["error_type"],
        "message": message
    }
