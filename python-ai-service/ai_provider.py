import os
import time
import requests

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


def post_with_retry(url, headers, payload, timeout, provider):

    max_attempts = 3

    for attempt in range(1, max_attempts + 1):

        try:
            response = requests.post(
                url,
                headers=headers,
                json=payload,
                timeout=timeout
            )

            if response.status_code in RETRYABLE_STATUS_CODES:

                if attempt < max_attempts:

                    retry_after = response.headers.get("Retry-After")

                    try:
                        delay = min(float(retry_after), 30) if retry_after else 2 ** attempt
                    except ValueError:
                        delay = 2 ** attempt

                    print(
                        f"{provider} returned HTTP "
                        f"{response.status_code}. "
                        f"Retrying in {delay} seconds "
                        f"({attempt}/{max_attempts})."
                    )

                    time.sleep(delay)
                    continue

            response.raise_for_status()
            return response

        except (requests.Timeout, requests.ConnectionError) as error:

            if attempt == max_attempts:
                raise RuntimeError(
                    f"{provider} connection failed after "
                    f"{max_attempts} attempts."
                ) from error

            delay = 2 ** attempt

            print(
                f"{provider} connection error. "
                f"Retrying in {delay} seconds."
            )

            time.sleep(delay)

        except requests.HTTPError as error:

            raise RuntimeError(
                f"{provider} returned HTTP "
                f"{response.status_code}: {response.text[:1000]}"
            ) from error

    raise RuntimeError(
        f"{provider} request failed after {max_attempts} attempts."
    )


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

        return {
            "provider": "gemini",
            "available": bool(GEMINI_API_KEY),
            "model": GEMINI_MODEL,
            "message": (
                "Gemini is configured."
                if GEMINI_API_KEY
                else "Gemini API key is missing."
            )
        }

    return {
        "provider": "ollama",
        "available": True,
        "model": OLLAMA_MODEL,
        "message": "Ollama is configured."
    }