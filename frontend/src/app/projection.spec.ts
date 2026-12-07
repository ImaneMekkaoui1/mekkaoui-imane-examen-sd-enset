import { HttpErrorResponse } from '@angular/common/http';
import { waitForProjection } from './projection';

it('attend une projection publiée après la commande', async () => {
  let reads = 0;
  const result = await waitForProjection(async () => {
    reads++;
    if (reads === 1) throw new HttpErrorResponse({ status: 404 });
    return reads === 2 ? 'PENDING' : 'EXECUTED';
  }, state => state === 'EXECUTED', 3, 0);
  expect(result).toBe('EXECUTED');
  expect(reads).toBe(3);
});

it('rend la main lorsque le délai est dépassé', async () => {
  expect(await waitForProjection(async () => 'PENDING', state => state === 'CANCELED', 2, 0))
    .toBeUndefined();
});

it('propage les erreurs définitives', async () => {
  await expect(waitForProjection(async () => {
    throw new HttpErrorResponse({ status: 403 });
  }, () => true, 3, 0)).rejects.toMatchObject({ status: 403 });
});
