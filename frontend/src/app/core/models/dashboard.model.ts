import { TeamCode } from './team.model';

export interface TeamDashboard {
  code: TeamCode;
  name: string;
  activeAgents: number;
  capacity: number;
  waiting: number;
  inProgress: number;
  completed: number;
  cancelled: number;
  occupancyRate: number;
  averageWaitingTimeSeconds: number | null;
  averageHandlingTimeSeconds: number | null;
}

export interface AgentDashboard {
  id: number;
  name: string;
  teamCode: TeamCode;
  active: boolean;
  activeAttendances: number;
  capacity: number;
  occupancyRate: number;
}

export interface DashboardSummary {
  totalAttendances: number;
  waiting: number;
  inProgress: number;
  completed: number;
  cancelled: number;
  activeAgents: number;
  totalCapacity: number;
  occupancyRate: number;
  averageWaitingTimeSeconds: number | null;
  averageHandlingTimeSeconds: number | null;
  teams: TeamDashboard[];
  agents: AgentDashboard[];
  generatedAt: string;
}

export type DashboardChangeReason =
  | 'INITIAL_SNAPSHOT'
  | 'ATTENDANCE_CREATED'
  | 'ATTENDANCE_COMPLETED'
  | 'AGENT_CREATED'
  | 'AGENT_STATUS_UPDATED';

export interface DashboardEvent {
  reason: DashboardChangeReason;
  summary: DashboardSummary;
}

export type DashboardStreamNotification =
  { type: 'open' } | { type: 'message'; event: DashboardEvent } | { type: 'error' };
