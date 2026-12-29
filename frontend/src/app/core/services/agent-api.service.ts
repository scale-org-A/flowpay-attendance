import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Agent, CreateAgentRequest, UpdateAgentStatusRequest } from '../models/agent.model';

@Injectable({ providedIn: 'root' })
export class AgentApiService {
  private readonly http = inject(HttpClient);
  private readonly endpoint = `${environment.apiUrl}/agents`;

  getAll(): Observable<Agent[]> {
    return this.http.get<Agent[]>(this.endpoint);
  }

  create(request: CreateAgentRequest): Observable<Agent> {
    return this.http.post<Agent>(this.endpoint, request);
  }

  updateStatus(id: number, request: UpdateAgentStatusRequest): Observable<Agent> {
    return this.http.patch<Agent>(`${this.endpoint}/${id}/status`, request);
  }
}
