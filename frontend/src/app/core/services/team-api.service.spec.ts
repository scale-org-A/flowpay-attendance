import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../../environments/environment';
import { Team } from '../models/team.model';
import { TeamApiService } from './team-api.service';

describe('TeamApiService', () => {
  let service: TeamApiService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });

    service = TestBed.inject(TeamApiService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('should list all teams', () => {
    const teams: Team[] = [
      { id: 1, code: 'CARDS', name: 'Time Cartões' },
      { id: 2, code: 'LOANS', name: 'Time Empréstimos' },
      { id: 3, code: 'OTHERS', name: 'Time Outros Assuntos' },
    ];

    service.getAll().subscribe((result) => expect(result).toEqual(teams));

    const request = httpMock.expectOne(`${environment.apiUrl}/teams`);
    expect(request.request.method).toBe('GET');
    request.flush(teams);
  });
});
