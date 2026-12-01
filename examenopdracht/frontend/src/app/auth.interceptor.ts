import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { AuthService } from './auth.service';

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const user = inject(AuthService).user();
  if (!user) return next(request);

  return next(
    request.clone({
      setHeaders: {
        'X-USER': user.id,
        'X-ROLE': user.role,
      },
    }),
  );
};
