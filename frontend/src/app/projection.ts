import { HttpErrorResponse } from '@angular/common/http';

export async function waitForProjection<T>(
  read: () => Promise<T>,
  matches: (value: T) => boolean,
  attempts = 20,
  delayMs = 350,
): Promise<T | undefined> {
  for (let attempt = 0; attempt < attempts; attempt++) {
    try {
      const result = await read();
      if (matches(result)) return result;
    } catch (error) {
      if (!(error instanceof HttpErrorResponse) || ![404, 503].includes(error.status)) throw error;
    }
    if (attempt + 1 < attempts) {
      await new Promise(resolve => setTimeout(resolve, delayMs));
    }
  }
  return undefined;
}
