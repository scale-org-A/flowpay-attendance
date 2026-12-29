import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../../environments/environment';
import { Agent } from '../models/agent.model';
import { AgentApiService } from './agent-api.service';

describe('AgentApiService', () => {
  let service: AgentApiService;
  let httpMock: HttpTestingController;

  const agent: Agent = {
    id: 3,
    name: 'João Silva',
    active: true,
    team: { id: 2, code: 'LOANS', name: 'Time Empréstimos' },
    lastAssignedAt: null,
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });

    service = TestBed.inject(AgentApiService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('should list all agents', () => {
    service.getAll().subscribe((result) => expect(result).toEqual([agent]));

    const request = httpMock.expectOne(`${environment.apiUrl}/agents`);
    expect(request.request.method).toBe('GET');
    request.flush([agent]);
  });

  it('should create an agent', () => {
    const payload = { name: 'João Silva', teamCode: 'LOANS' as const };

    service.create(payload).subscribe((result) => expect(result).toEqual(agent));

    const request = httpMock.expectOne(`${environment.apiUrl}/agents`);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(payload);
    request.flush(agent);
  });

  it('should update an agent status', () => {
    const inactiveAgent = { ...agent, active: false };

    service.updateStatus(agent.id, { active: false }).subscribe((result) => {
      expect(result).toEqual(inactiveAgent);
    });

    const request = httpMock.expectOne(`${environment.apiUrl}/agents/${agent.id}/status`);
    expect(request.request.method).toBe('PATCH');
    expect(request.request.body).toEqual({ active: false });
    request.flush(inactiveAgent);
  });
});
