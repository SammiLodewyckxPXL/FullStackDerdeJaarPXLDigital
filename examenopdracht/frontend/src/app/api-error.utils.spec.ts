import { HttpErrorResponse } from '@angular/common/http';
import { toApiError } from './api-error.utils';

describe('toApiError', () => {
  it('uses the API error body when available', () => {
    const response = new HttpErrorResponse({
      status: 409,
      error: {
        code: 'DELIVERY_SLOT_FULL',
        message: 'Dit leverslot is vol.',
        path: '/api/orders',
        timestamp: '2026-12-01T10:00:00.000Z',
        traceId: 'trace-1',
        details: [],
      },
    });

    const result = toApiError(response, 'Fallback');

    expect(result.code).toBe('DELIVERY_SLOT_FULL');
    expect(result.message).toBe('Dit leverslot is vol.');
    expect(result.status).toBe(409);
    expect(result.path).toBe('/api/orders');
    expect(result.traceId).toBe('trace-1');
  });

  it('falls back when the response has no API error body', () => {
    const result = toApiError(new HttpErrorResponse({ status: 503 }), 'Dienst niet bereikbaar');

    expect(result.code).toBe('UNKNOWN_ERROR');
    expect(result.message).toBe('Dienst niet bereikbaar');
    expect(result.status).toBe(503);
    expect(result.timestamp).toBeTruthy();
    expect(result.details).toEqual([]);
  });
});
