type AndroidCommand = {
  command: "snapshot" | "text" | "click" | "fill" | "wait" | "navigate";
  target?: string;
  value?: string;
};

const DEFAULT_URL = "http://127.0.0.1:17321/command";

async function command(request: AndroidCommand) {
  const endpoint = process.env.EGO_ANDROID_BROWSER_URL || DEFAULT_URL;
  const response = await fetch(endpoint, {
    method: "POST",
    headers: { "content-type": "application/json" },
    body: JSON.stringify(request),
  });
  const result = (await response.json()) as Record<string, unknown>;
  if (!response.ok || result.error) {
    throw new Error(String(result.error || `Android browser HTTP ${response.status}`));
  }
  return result;
}

export const androidBrowser = {
  snapshot: () => command({ command: "snapshot" }),
  text: () => command({ command: "text" }),
  click: (target: string) => command({ command: "click", target }),
  fill: (target: string, value: string) =>
    command({ command: "fill", target, value }),
  wait: (target: string) => command({ command: "wait", target }),
  navigate: (url: string) => command({ command: "navigate", value: url }),
};
