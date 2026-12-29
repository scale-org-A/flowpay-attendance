import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Attendance, AttendanceFilters, CreateAttendanceRequest } from '../models/attendance.model';
import { PageResponse } from '../models/page-response.model';

@Injectable({ providedIn: 'root' })
export class AttendanceApiService {
  private readonly http = inject(HttpClient);
  private readonly endpoint = `${environment.apiUrl}/attendances`;

  search(filters: AttendanceFilters): Observable<PageResponse<Attendance>> {
    let params = new HttpParams()
      .set('page', filters.page)
      .set('size', filters.size)
      .set('direction', filters.direction);

    if (filters.status) {
      params = params.set('status', filters.status);
    }
    if (filters.teamCode) {
      params = params.set('teamCode', filters.teamCode);
    }
    if (filters.subject) {
      params = params.set('subject', filters.subject);
    }
    if (filters.agentId !== undefined) {
      params = params.set('agentId', filters.agentId);
    }
    if (filters.createdFrom) {
      params = params.set('createdFrom', filters.createdFrom);
    }
    if (filters.createdTo) {
      params = params.set('createdTo', filters.createdTo);
    }

    return this.http.get<PageResponse<Attendance>>(this.endpoint, { params });
  }

  create(request: CreateAttendanceRequest): Observable<Attendance> {
    return this.http.post<Attendance>(this.endpoint, request);
  }

  complete(id: number): Observable<Attendance> {
    return this.http.patch<Attendance>(`${this.endpoint}/${id}/complete`, null);
  }
}
