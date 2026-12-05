const LOG_API = "/api/ingest/logs";

export async function sendLog(level, message) {
  try {
    const response = await fetch(LOG_API, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        application: "CampusConnect Live Demo",
        level,
        message,
      }),
    });

    if (!response.ok) {
      throw new Error(`Telemetry failed: ${response.status}`);
    }

    const result = await response.json();

    console.log("[CampusConnect -> INCIDENTRA]", result);

    return result;
  } catch (error) {
    console.error("[INCIDENTRA Integration Error]", error);
    return null;
  }
}