import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Team } from '../models/team.model';

@Injectable({ providedIn: 'root' })
export class TeamApiService {
  private readonly http = inject(HttpClient);
  private readonly endpoint = `${environment.apiUrl}/teams`;

  getAll(): Observable<Team[]> {
    return this.http.get<Team[]>(this.endpoint);
  }
}
