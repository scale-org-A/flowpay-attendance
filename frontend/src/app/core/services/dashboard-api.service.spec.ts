import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../../environments/environment';
import { DashboardSummary, DashboardStreamNotification } from '../models/dashboard.model';
import { DashboardApiService } from './dashboard-api.service';

class FakeEventSource {
  static instances: FakeEventSource[] = [];

  readonly listeners = new Map<string, Array<(event: Event) => void>>();
  onopen: ((event: Event) => void) | null = null;
  onerror: ((event: Event) => void) | null = null;
  close = vi.fn();

  constructor(readonly url: string | URL) {
    FakeEventSource.instances.push(this);
  }

  addEventListener(type: string, listener: EventListenerOrEventListenerObject): void {
    const callback: (event: Event) => void =
      typeof listener === 'function' ? listener : (event) => listener.handleEvent(event);
    const callbacks = this.listeners.get(type) ?? [];
    callbacks.push(callback);
    this.listeners.set(type, callbacks);
  }

  emitOpen(): void {
    this.onopen?.(new Event('open'));
  }

  emitError(): void {
    this.onerror?.(new Event('error'));
  }

  emitDashboardUpdate(data: string): void {
    const event = new MessageEvent<string>('dashboard-update', { data });
    for (const listener of this.listeners.get('dashboard-update') ?? []) {
      listener(event);
    }
  }
}

describe('DashboardApiService', () => {
  let service: DashboardApiService;
  let httpMock: HttpTestingController;
  let originalEventSource: typeof EventSource;

  const summary: DashboardSummary = {
    totalAttendances: 4,
    waiting: 1,
    inProgress: 2,
    completed: 1,
    cancelled: 0,
    activeAgents: 2,
    totalCapacity: 6,
    occupancyRate: 33.33,
    averageWaitingTimeSeconds: 20,
    averageHandlingTimeSeconds: 120,
    teams: [],
    agents: [],
    generatedAt: '2026-06-28T12:00:00Z',
  };

  beforeEach(() => {
    originalEventSource = globalThis.EventSource;
    FakeEventSource.instances = [];
    globalThis.EventSource = FakeEventSource as unknown as typeof EventSource;

    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });

    service = TestBed.inject(DashboardApiService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
    globalThis.EventSource = originalEventSource;
  });

  it('should load the dashboard summary', () => {
    service.getSummary().subscribe((result) => expect(result).toEqual(summary));

    const request = httpMock.expectOne(`${environment.apiUrl}/dashboard/summary`);
    expect(request.request.method).toBe('GET');
    request.flush(summary);
  });

  it('should emit connection and dashboard events from SSE', () => {
    const notifications: DashboardStreamNotification[] = [];
    const subscription = service.streamUpdates().subscribe((notification) => {
      notifications.push(notification);
    });

    const source = FakeEventSource.instances[0];
    expect(source.url).toBe(`${environment.apiUrl}/dashboard/events`);

    source.emitOpen();
    source.emitDashboardUpdate(
      JSON.stringify({ reason: 'ATTENDANCE_CREATED', summary }),
    );

    expect(notifications).toEqual([
      { type: 'open' },
      {
        type: 'message',
        event: { reason: 'ATTENDANCE_CREATED', summary },
      },
    ]);

    subscription.unsubscribe();
    expect(source.close).toHaveBeenCalledOnce();
  });

  it('should emit an error notification for malformed SSE data', () => {
    const notifications: DashboardStreamNotification[] = [];
    const subscription = service.streamUpdates().subscribe((notification) => {
      notifications.push(notification);
    });

    FakeEventSource.instances[0].emitDashboardUpdate('{invalid-json');

    expect(notifications).toEqual([{ type: 'error' }]);
    subscription.unsubscribe();
  });

  it('should emit an error notification when the connection fails', () => {
    const notifications: DashboardStreamNotification[] = [];
    const subscription = service.streamUpdates().subscribe((notification) => {
      notifications.push(notification);
    });

    FakeEventSource.instances[0].emitError();

    expect(notifications).toEqual([{ type: 'error' }]);
    subscription.unsubscribe();
  });
});
