export function delay(ms = 280): Promise<void> {
  return new Promise((resolve) => window.setTimeout(resolve, ms))
}
