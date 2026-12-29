import { Team, TeamCode } from './team.model';

export interface Agent {
  id: number;
  name: string;
  active: boolean;
  team: Team;
  lastAssignedAt: string | null;
}

export interface CreateAgentRequest {
  name: string;
  teamCode: TeamCode;
}

export interface UpdateAgentStatusRequest {
  active: boolean;
}
