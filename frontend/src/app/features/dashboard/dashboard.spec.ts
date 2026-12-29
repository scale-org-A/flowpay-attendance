import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, Subject, throwError } from 'rxjs';
import { Agent } from '../../core/models/agent.model';
import { Attendance } from '../../core/models/attendance.model';
import {
  DashboardStreamNotification,
  DashboardSummary,
} from '../../core/models/dashboard.model';
import { PageResponse } from '../../core/models/page-response.model';
import { Team } from '../../core/models/team.model';
import { AgentApiService } from '../../core/services/agent-api.service';
import { AttendanceApiService } from '../../core/services/attendance-api.service';
import { DashboardApiService } from '../../core/services/dashboard-api.service';
import { TeamApiService } from '../../core/services/team-api.service';
import { Dashboard } from './dashboard';

describe('Dashboard', () => {
  let fixture: ComponentFixture<Dashboard>;
  let component: Dashboard;
  let eventStream: Subject<DashboardStreamNotification>;

  const cardsTeam: Team = { id: 1, code: 'CARDS', name: 'Time Cartões' };
  const loansTeam: Team = { id: 2, code: 'LOANS', name: 'Time Empréstimos' };
  const teams: Team[] = [cardsTeam, loansTeam];

  const activeAgent: Agent = {
    id: 1,
    name: 'Ana Souza',
    active: true,
    team: cardsTeam,
    lastAssignedAt: '2026-06-28T12:00:00Z',
  };

  const attendance: Attendance = {
    id: 10,
    customerName: 'Maria Silva',
    subject: 'CARD_PROBLEM',
    description: 'Cartão recusado',
    status: 'IN_PROGRESS',
    team: cardsTeam,
    agent: { id: activeAgent.id, name: activeAgent.name },
    createdAt: '2026-06-28T12:00:00Z',
    assignedAt: '2026-06-28T12:00:01Z',
    completedAt: null,
  };

  const pageResponse: PageResponse<Attendance> = {
    content: [attendance],
    page: 0,
    size: 10,
    totalElements: 1,
    totalPages: 1,
    first: true,
    last: true,
  };

  const summary: DashboardSummary = {
    totalAttendances: 1,
    waiting: 0,
    inProgress: 1,
    completed: 0,
    cancelled: 0,
    activeAgents: 1,
    totalCapacity: 3,
    occupancyRate: 33.33,
    averageWaitingTimeSeconds: 1,
    averageHandlingTimeSeconds: null,
    teams: [
      {
        code: 'CARDS',
        name: 'Time Cartões',
        activeAgents: 1,
        capacity: 3,
        waiting: 0,
        inProgress: 1,
        completed: 0,
        cancelled: 0,
        occupancyRate: 33.33,
        averageWaitingTimeSeconds: 1,
        averageHandlingTimeSeconds: null,
      },
    ],
    agents: [
      {
        id: activeAgent.id,
        name: activeAgent.name,
        teamCode: 'CARDS',
        active: true,
        activeAttendances: 1,
        capacity: 3,
        occupancyRate: 33.33,
      },
    ],
    generatedAt: '2026-06-28T12:00:00Z',
  };

  const attendanceApiMock = {
    search: vi.fn(),
    create: vi.fn(),
    complete: vi.fn(),
  };

  const dashboardApiMock = {
    getSummary: vi.fn(),
    streamUpdates: vi.fn(),
  };

  const agentApiMock = {
    getAll: vi.fn(),
    create: vi.fn(),
    updateStatus: vi.fn(),
  };

  const teamApiMock = {
    getAll: vi.fn(),
  };

  beforeEach(async () => {
    vi.clearAllMocks();
    eventStream = new Subject<DashboardStreamNotification>();

    attendanceApiMock.search.mockReturnValue(of(pageResponse));
    dashboardApiMock.getSummary.mockReturnValue(of(summary));
    dashboardApiMock.streamUpdates.mockReturnValue(eventStream.asObservable());
    agentApiMock.getAll.mockReturnValue(of([activeAgent]));
    teamApiMock.getAll.mockReturnValue(of(teams));

    await TestBed.configureTestingModule({
      imports: [Dashboard],
      providers: [
        { provide: AttendanceApiService, useValue: attendanceApiMock },
        { provide: DashboardApiService, useValue: dashboardApiMock },
        { provide: AgentApiService, useValue: agentApiMock },
        { provide: TeamApiService, useValue: teamApiMock },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(Dashboard);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach(() => eventStream.complete());

  it('should load summary and attendances on initialization', () => {
    expect(dashboardApiMock.getSummary).toHaveBeenCalledOnce();
    expect(attendanceApiMock.search).toHaveBeenCalledWith({
      status: undefined,
      teamCode: undefined,
      subject: undefined,
      page: 0,
      size: 10,
      direction: 'DESC',
    });
    expect(component.summary()).toEqual(summary);
    expect(component.attendances()).toEqual(pageResponse);
    expect(component.summaryLoading()).toBe(false);
    expect(component.attendancesLoading()).toBe(false);
  });

  it('should react to SSE connection, error and dashboard messages', () => {
    attendanceApiMock.search.mockClear();

    eventStream.next({ type: 'open' });
    expect(component.connectionState()).toBe('connected');

    eventStream.next({ type: 'error' });
    expect(component.connectionState()).toBe('reconnecting');

    const updatedSummary = {
      ...summary,
      totalAttendances: 2,
      waiting: 1,
      generatedAt: '2026-06-28T12:01:00Z',
    };

    eventStream.next({
      type: 'message',
      event: { reason: 'ATTENDANCE_CREATED', summary: updatedSummary },
    });

    expect(component.connectionState()).toBe('connected');
    expect(component.lastEvent()).toBe('ATTENDANCE_CREATED');
    expect(component.summary()).toEqual(updatedSummary);
    expect(attendanceApiMock.search).toHaveBeenCalledOnce();
  });

  it('should apply a status filter and return to the first page', () => {
    attendanceApiMock.search.mockClear();
    component.page.set(3);

    component.setStatusFilter({ target: { value: 'WAITING' } } as unknown as Event);

    expect(component.statusFilter()).toBe('WAITING');
    expect(component.page()).toBe(0);
    expect(attendanceApiMock.search).toHaveBeenCalledWith({
      status: 'WAITING',
      teamCode: undefined,
      subject: undefined,
      page: 0,
      size: 10,
      direction: 'DESC',
    });
  });

  it('should not create an attendance when the form is invalid', () => {
    component.openCreateDialog();
    component.submitCreateAttendance();

    expect(attendanceApiMock.create).not.toHaveBeenCalled();
    expect(component.createForm.controls.customerName.touched).toBe(true);
    expect(component.createForm.controls.subject.touched).toBe(true);
  });

  it('should create an attendance and refresh the dashboard', () => {
    const waitingAttendance: Attendance = {
      ...attendance,
      id: 11,
      customerName: 'Cliente em fila',
      status: 'WAITING',
      agent: null,
      assignedAt: null,
    };
    attendanceApiMock.create.mockReturnValue(of(waitingAttendance));
    dashboardApiMock.getSummary.mockClear();
    attendanceApiMock.search.mockClear();

    component.openCreateDialog();
    component.createForm.setValue({
      customerName: '  Cliente em fila  ',
      subject: 'CARD_PROBLEM',
      description: '   ',
    });

    component.submitCreateAttendance();

    expect(attendanceApiMock.create).toHaveBeenCalledWith({
      customerName: 'Cliente em fila',
      subject: 'CARD_PROBLEM',
      description: null,
    });
    expect(component.createDialogOpen()).toBe(false);
    expect(component.createSubmitting()).toBe(false);
    expect(component.operationMessage()).toEqual({
      type: 'success',
      text: 'Atendimento #11 criado e colocado na fila.',
    });
    expect(dashboardApiMock.getSummary).toHaveBeenCalledOnce();
    expect(attendanceApiMock.search).toHaveBeenCalledOnce();
  });

  it('should show backend validation errors when attendance creation fails', () => {
    attendanceApiMock.create.mockReturnValue(
      throwError(
        () =>
          new HttpErrorResponse({
            status: 400,
            error: {
              fieldErrors: {
                customerName: 'O nome do cliente é inválido.',
              },
            },
          }),
      ),
    );

    component.openCreateDialog();
    component.createForm.setValue({
      customerName: 'Maria',
      subject: 'CARD_PROBLEM',
      description: '',
    });
    component.submitCreateAttendance();

    expect(component.createError()).toBe('O nome do cliente é inválido.');
    expect(component.createDialogOpen()).toBe(true);
    expect(component.createSubmitting()).toBe(false);
  });

  it('should complete an in-progress attendance and refresh the dashboard', () => {
    const completed: Attendance = {
      ...attendance,
      status: 'COMPLETED',
      completedAt: '2026-06-28T12:30:00Z',
    };
    attendanceApiMock.complete.mockReturnValue(of(completed));
    dashboardApiMock.getSummary.mockClear();
    attendanceApiMock.search.mockClear();

    component.askToComplete(attendance);
    component.confirmCompletion();

    expect(attendanceApiMock.complete).toHaveBeenCalledWith(attendance.id);
    expect(component.completionCandidate()).toBeNull();
    expect(component.completionSubmitting()).toBe(false);
    expect(component.operationMessage()).toEqual({
      type: 'success',
      text: 'Atendimento #10 concluído. A fila do time foi redistribuída.',
    });
    expect(dashboardApiMock.getSummary).toHaveBeenCalledOnce();
    expect(attendanceApiMock.search).toHaveBeenCalledOnce();
  });

  it('should load agents and teams when management is opened', () => {
    component.openAgentsDialog();

    expect(agentApiMock.getAll).toHaveBeenCalledOnce();
    expect(teamApiMock.getAll).toHaveBeenCalledOnce();
    expect(component.managedAgents()).toEqual([activeAgent]);
    expect(component.availableTeams()).toEqual(teams);
    expect(component.agentsDialogOpen()).toBe(true);
    expect(component.agentsLoading()).toBe(false);
  });

  it('should create an agent and refresh management and dashboard data', () => {
    const createdAgent: Agent = {
      id: 2,
      name: 'João Silva',
      active: true,
      team: loansTeam,
      lastAssignedAt: null,
    };
    agentApiMock.create.mockReturnValue(of(createdAgent));
    dashboardApiMock.getSummary.mockClear();
    attendanceApiMock.search.mockClear();
    agentApiMock.getAll.mockClear();
    teamApiMock.getAll.mockClear();

    component.createAgentForm.setValue({
      name: '  João Silva  ',
      teamCode: 'LOANS',
    });
    component.submitCreateAgent();

    expect(agentApiMock.create).toHaveBeenCalledWith({
      name: 'João Silva',
      teamCode: 'LOANS',
    });
    expect(component.operationMessage()).toEqual({
      type: 'success',
      text: 'João Silva foi cadastrado no Time Empréstimos.',
    });
    expect(component.agentSubmitting()).toBe(false);
    expect(agentApiMock.getAll).toHaveBeenCalledOnce();
    expect(teamApiMock.getAll).toHaveBeenCalledOnce();
    expect(dashboardApiMock.getSummary).toHaveBeenCalledOnce();
    expect(attendanceApiMock.search).toHaveBeenCalledOnce();
  });

  it('should confirm an agent status change using its current load', () => {
    const inactiveAgent = { ...activeAgent, active: false };
    agentApiMock.updateStatus.mockReturnValue(of(inactiveAgent));

    component.askToChangeAgentStatus(activeAgent);

    expect(component.agentStatusCandidate()).toEqual({
      agent: activeAgent,
      targetActive: false,
      activeAttendances: 1,
    });

    component.confirmAgentStatusChange();

    expect(agentApiMock.updateStatus).toHaveBeenCalledWith(activeAgent.id, { active: false });
    expect(component.agentStatusCandidate()).toBeNull();
    expect(component.agentStatusSubmitting()).toBe(false);
    expect(component.operationMessage()).toEqual({
      type: 'success',
      text: 'Status de Ana Souza alterado para inativo.',
    });
  });

  it('should format durations and classify occupancy rates', () => {
    expect(component.formatDuration(null)).toBe('Sem dados');
    expect(component.formatDuration(45)).toBe('45s');
    expect(component.formatDuration(180)).toBe('3min');
    expect(component.formatDuration(3660)).toBe('1h 1min');

    expect(component.occupancyClass(59)).toBe('occupancy-low');
    expect(component.occupancyClass(60)).toBe('occupancy-medium');
    expect(component.occupancyClass(85)).toBe('occupancy-high');

    const teamWithoutActiveCapacity = {
      ...summary.teams[0],
      activeAgents: 0,
      capacity: 0,
      inProgress: 1,
      occupancyRate: 0,
    };

    expect(component.teamHasCapacityAlert(teamWithoutActiveCapacity)).toBe(true);
    expect(component.teamOccupancyLabel(teamWithoutActiveCapacity)).toBe('Sem capacidade ativa');
    expect(component.teamOccupancyWidth(teamWithoutActiveCapacity)).toBe(100);
    expect(component.teamOccupancyClass(teamWithoutActiveCapacity)).toBe('occupancy-high');
  });
});
