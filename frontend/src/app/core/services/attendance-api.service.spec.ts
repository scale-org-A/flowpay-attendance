import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../../environments/environment';
import { Attendance } from '../models/attendance.model';
import { PageResponse } from '../models/page-response.model';
import { AttendanceApiService } from './attendance-api.service';

describe('AttendanceApiService', () => {
  let service: AttendanceApiService;
  let httpMock: HttpTestingController;

  const attendance: Attendance = {
    id: 7,
    customerName: 'Maria Silva',
    subject: 'CARD_PROBLEM',
    description: 'Cartão recusado',
    status: 'IN_PROGRESS',
    team: { id: 1, code: 'CARDS', name: 'Time Cartões' },
    agent: { id: 2, name: 'Ana Souza' },
    createdAt: '2026-06-28T12:00:00Z',
    assignedAt: '2026-06-28T12:00:01Z',
    completedAt: null,
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });

    service = TestBed.inject(AttendanceApiService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('should search attendances with filters and pagination', () => {
    const response: PageResponse<Attendance> = {
      content: [attendance],
      page: 1,
      size: 20,
      totalElements: 21,
      totalPages: 2,
      first: false,
      last: true,
    };

    service
      .search({
        status: 'IN_PROGRESS',
        teamCode: 'CARDS',
        subject: 'CARD_PROBLEM',
        agentId: 2,
        createdFrom: '2026-06-01T00:00:00Z',
        createdTo: '2026-06-30T23:59:59Z',
        page: 1,
        size: 20,
        direction: 'ASC',
      })
      .subscribe((result) => expect(result).toEqual(response));

    const request = httpMock.expectOne((candidate) => candidate.url === `${environment.apiUrl}/attendances`);

    expect(request.request.method).toBe('GET');
    expect(request.request.params.get('status')).toBe('IN_PROGRESS');
    expect(request.request.params.get('teamCode')).toBe('CARDS');
    expect(request.request.params.get('subject')).toBe('CARD_PROBLEM');
    expect(request.request.params.get('agentId')).toBe('2');
    expect(request.request.params.get('createdFrom')).toBe('2026-06-01T00:00:00Z');
    expect(request.request.params.get('createdTo')).toBe('2026-06-30T23:59:59Z');
    expect(request.request.params.get('page')).toBe('1');
    expect(request.request.params.get('size')).toBe('20');
    expect(request.request.params.get('direction')).toBe('ASC');

    request.flush(response);
  });

  it('should create an attendance', () => {
    const payload = {
      customerName: 'Maria Silva',
      subject: 'CARD_PROBLEM' as const,
      description: 'Cartão recusado',
    };

    service.create(payload).subscribe((result) => expect(result).toEqual(attendance));

    const request = httpMock.expectOne(`${environment.apiUrl}/attendances`);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(payload);
    request.flush(attendance);
  });

  it('should complete an attendance', () => {
    const completed = {
      ...attendance,
      status: 'COMPLETED' as const,
      completedAt: '2026-06-28T12:30:00Z',
    };

    service.complete(attendance.id).subscribe((result) => expect(result).toEqual(completed));

    const request = httpMock.expectOne(`${environment.apiUrl}/attendances/${attendance.id}/complete`);
    expect(request.request.method).toBe('PATCH');
    expect(request.request.body).toBeNull();
    request.flush(completed);
  });
});
