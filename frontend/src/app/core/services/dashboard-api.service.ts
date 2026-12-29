import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  DashboardEvent,
  DashboardStreamNotification,
  DashboardSummary,
} from '../models/dashboard.model';

@Injectable({ providedIn: 'root' })
export class DashboardApiService {
  private readonly http = inject(HttpClient);
  private readonly endpoint = `${environment.apiUrl}/dashboard`;

  getSummary(): Observable<DashboardSummary> {
    return this.http.get<DashboardSummary>(`${this.endpoint}/summary`);
  }

  streamUpdates(): Observable<DashboardStreamNotification> {
    return new Observable<DashboardStreamNotification>((subscriber) => {
      const source = new EventSource(`${this.endpoint}/events`);

      source.onopen = () => subscriber.next({ type: 'open' });

      source.addEventListener('dashboard-update', (rawEvent) => {
        try {
          const message = rawEvent as MessageEvent<string>;
          const event = JSON.parse(message.data) as DashboardEvent;
          subscriber.next({ type: 'message', event });
        } catch {
          subscriber.next({ type: 'error' });
        }
      });

      source.onerror = () => subscriber.next({ type: 'error' });

      return () => source.close();
    });
  }
}
