import { HttpErrorResponse } from '@angular/common/http';
import { ApiError } from '../models/models';

export function toApiError(error: HttpErrorResponse, fallbackMessage: string): ApiError {
  const body = error.error as Partial<ApiError> | null;

  return {
    code: body?.code ?? 'UNKNOWN_ERROR',
    message: body?.message ?? fallbackMessage,
    status: error.status,
    path: body?.path ?? '',
    timestamp: body?.timestamp ?? new Date().toISOString(),
    traceId: body?.traceId,
    details: body?.details ?? [],
  };
}
