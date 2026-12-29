import { Team, TeamCode } from './team.model';

export type AttendanceStatus = 'WAITING' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED';
export type AttendanceSubject = 'CARD_PROBLEM' | 'LOAN_APPLICATION' | 'OTHER';
export type SortDirection = 'ASC' | 'DESC';

export interface AttendanceAgent {
  id: number;
  name: string;
}

export interface Attendance {
  id: number;
  customerName: string;
  subject: AttendanceSubject;
  description: string | null;
  status: AttendanceStatus;
  team: Team;
  agent: AttendanceAgent | null;
  createdAt: string;
  assignedAt: string | null;
  completedAt: string | null;
}

export interface CreateAttendanceRequest {
  customerName: string;
  subject: AttendanceSubject;
  description?: string | null;
}

export interface AttendanceFilters {
  status?: AttendanceStatus;
  teamCode?: TeamCode;
  subject?: AttendanceSubject;
  agentId?: number;
  createdFrom?: string;
  createdTo?: string;
  page: number;
  size: number;
  direction: SortDirection;
}
