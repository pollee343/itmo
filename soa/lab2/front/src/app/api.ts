import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { firstValueFrom, timeout } from 'rxjs';
import { API_URLS } from './api-config';

export const COUNTRIES = ['SPAIN', 'CHINA', 'VATICAN', 'NORTH_KOREA'] as const;
export const COLORS = ['GREEN', 'RED', 'BLACK', 'BLUE', 'YELLOW', 'WHITE', 'BROWN'] as const;
export type Country = (typeof COUNTRIES)[number];
export type Color = (typeof COLORS)[number];
export interface PersonInput {
  name: string;
  coordinates: { x: number; y: number };
  height: number;
  birthday: string | null;
  weight: number | null;
  nationality: Country;
  hairColor: Color;
  eyeColor: Color;
  location: { x: number; y: number; name: string | null } | null;
}
export interface Person extends PersonInput {
  id: number;
  creationDate: string;
}
export interface PersonPage {
  items: Person[];
  nextoffset: number | null;
}
export interface CountResponse {
  count: number;
}
export type Query = Record<string, string | number | string[]>;

@Injectable({ providedIn: 'root' })
export class Api {
  private readonly http = inject(HttpClient);
  private readonly personUrl = API_URLS.person;
  private readonly demographyUrl = API_URLS.demography;

  request<T>(
    method: string,
    path: string,
    query: Query = {},
    body?: PersonInput,
    demography = false,
  ): Promise<T> {
    let params = new HttpParams();
    for (const [key, value] of Object.entries(query)) {
      for (const item of Array.isArray(value) ? value : [value]) params = params.append(key, item);
    }
    return firstValueFrom(
      this.http
        .request<T>(method, `${demography ? this.demographyUrl : this.personUrl}${path}`, {
          params,
          body,
        })
        .pipe(timeout(20000)),
    );
  }
}

export function errorMessage(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    if (error.status === 0)
      return 'Не удалось подключиться к сервису Демографии';
    const body = error.error;
    const message = typeof body === 'object' && body !== null ? body.message : null;
    const code = typeof body === 'object' && body !== null ? body.code : null;
    return `HTTP ${error.status}${code ? ` · ${code}` : ''}. ${message || 'Сервис не смог выполнить запрос.'}`;
  }
  if (error instanceof Error && error.name === 'TimeoutError')
    return 'Сервис не ответил за 20 секунд. Повторите запрос.';
  return error instanceof Error ? error.message : 'Не удалось выполнить операцию.';
}
