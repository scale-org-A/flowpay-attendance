import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnInit,
  computed,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { finalize, forkJoin } from 'rxjs';
import { Agent, CreateAgentRequest } from '../../core/models/agent.model';
import { ApiErrorResponse } from '../../core/models/api-error.model';
import {
  Attendance,
  AttendanceStatus,
  AttendanceSubject,
  CreateAttendanceRequest,
} from '../../core/models/attendance.model';
import {
  AgentDashboard,
  DashboardChangeReason,
  DashboardSummary,
  TeamDashboard,
} from '../../core/models/dashboard.model';
import { PageResponse } from '../../core/models/page-response.model';
import { Team, TeamCode } from '../../core/models/team.model';
import { AgentApiService } from '../../core/services/agent-api.service';
import { AttendanceApiService } from '../../core/services/attendance-api.service';
import { DashboardApiService } from '../../core/services/dashboard-api.service';
import { TeamApiService } from '../../core/services/team-api.service';

interface OperationMessage {
  type: 'success' | 'error';
  text: string;
}

interface AgentStatusChange {
  agent: Agent;
  targetActive: boolean;
  activeAttendances: number;
}

@Component({
  selector: 'app-dashboard',
  imports: [DatePipe, ReactiveFormsModule],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Dashboard implements OnInit {
  private readonly agentApi = inject(AgentApiService);
  private readonly attendanceApi = inject(AttendanceApiService);
  private readonly dashboardApi = inject(DashboardApiService);
  private readonly teamApi = inject(TeamApiService);
  private readonly destroyRef = inject(DestroyRef);

  readonly summary = signal<DashboardSummary | null>(null);
  readonly attendances = signal<PageResponse<Attendance> | null>(null);
  readonly summaryLoading = signal(true);
  readonly attendancesLoading = signal(true);
  readonly errorMessage = signal<string | null>(null);
  readonly operationMessage = signal<OperationMessage | null>(null);
  readonly connectionState = signal<'connecting' | 'connected' | 'reconnecting'>('connecting');
  readonly lastEvent = signal<DashboardChangeReason | null>(null);

  readonly statusFilter = signal<AttendanceStatus | ''>('');
  readonly teamFilter = signal<TeamCode | ''>('');
  readonly subjectFilter = signal<AttendanceSubject | ''>('');
  readonly page = signal(0);
  readonly pageSize = signal(10);

  readonly createDialogOpen = signal(false);
  readonly createSubmitting = signal(false);
  readonly createError = signal<string | null>(null);
  readonly completionCandidate = signal<Attendance | null>(null);
  readonly completionSubmitting = signal(false);
  readonly completionError = signal<string | null>(null);

  readonly agentsDialogOpen = signal(false);
  readonly managedAgents = signal<Agent[]>([]);
  readonly availableTeams = signal<Team[]>([]);
  readonly agentsLoading = signal(false);
  readonly agentSubmitting = signal(false);
  readonly agentError = signal<string | null>(null);
  readonly agentStatusCandidate = signal<AgentStatusChange | null>(null);
  readonly agentStatusSubmitting = signal(false);

  readonly createForm = new FormGroup({
    customerName: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.pattern(/\S/), Validators.maxLength(150)],
    }),
    subject: new FormControl<AttendanceSubject | null>(null, {
      validators: [Validators.required],
    }),
    description: new FormControl('', {
      nonNullable: true,
      validators: [Validators.maxLength(3000)],
    }),
  });

  readonly createAgentForm = new FormGroup({
    name: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.pattern(/\S/), Validators.maxLength(150)],
    }),
    teamCode: new FormControl<TeamCode | null>(null, {
      validators: [Validators.required],
    }),
  });

  readonly hasActiveFilters = computed(() =>
    Boolean(this.statusFilter() || this.teamFilter() || this.subjectFilter()),
  );

  readonly statusOptions: ReadonlyArray<{ value: AttendanceStatus; label: string }> = [
    { value: 'WAITING', label: 'Na fila' },
    { value: 'IN_PROGRESS', label: 'Em atendimento' },
    { value: 'COMPLETED', label: 'Concluído' },
    { value: 'CANCELLED', label: 'Cancelado' },
  ];

  readonly teamOptions: ReadonlyArray<{ value: TeamCode; label: string }> = [
    { value: 'CARDS', label: 'Cartões' },
    { value: 'LOANS', label: 'Empréstimos' },
    { value: 'OTHERS', label: 'Outros assuntos' },
  ];

  readonly subjectOptions: ReadonlyArray<{ value: AttendanceSubject; label: string }> = [
    { value: 'CARD_PROBLEM', label: 'Problemas com cartão' },
    { value: 'LOAN_APPLICATION', label: 'Contratação de empréstimo' },
    { value: 'OTHER', label: 'Outro assunto' },
  ];

  ngOnInit(): void {
    this.refreshAll();
    this.connectToEvents();
  }

  refreshAll(): void {
    this.errorMessage.set(null);
    this.loadSummary();
    this.loadAttendances();
  }

  openCreateDialog(): void {
    this.createForm.reset({ customerName: '', subject: null, description: '' });
    this.createError.set(null);
    this.createDialogOpen.set(true);
  }

  closeCreateDialog(): void {
    if (this.createSubmitting()) {
      return;
    }
    this.createDialogOpen.set(false);
    this.createError.set(null);
  }

  submitCreateAttendance(): void {
    this.createForm.markAllAsTouched();
    if (this.createForm.invalid || this.createSubmitting()) {
      return;
    }

    const subject = this.createForm.controls.subject.value;
    if (!subject) {
      return;
    }

    const description = this.createForm.controls.description.value.trim();
    const request: CreateAttendanceRequest = {
      customerName: this.createForm.controls.customerName.value.trim(),
      subject,
      description: description || null,
    };

    this.createSubmitting.set(true);
    this.createError.set(null);

    this.attendanceApi
      .create(request)
      .pipe(finalize(() => this.createSubmitting.set(false)))
      .subscribe({
        next: (attendance) => {
          this.createDialogOpen.set(false);
          this.operationMessage.set({
            type: 'success',
            text:
              attendance.status === 'WAITING'
                ? `Atendimento #${attendance.id} criado e colocado na fila.`
                : `Atendimento #${attendance.id} criado e atribuído a ${attendance.agent?.name ?? 'um atendente'}.`,
          });
          this.page.set(0);
          this.refreshAll();
        },
        error: (error: unknown) => {
          this.createError.set(
            this.extractApiError(error, 'Não foi possível criar o atendimento.'),
          );
        },
      });
  }

  openAgentsDialog(): void {
    this.createAgentForm.reset({ name: '', teamCode: null });
    this.agentError.set(null);
    this.agentStatusCandidate.set(null);
    this.agentsDialogOpen.set(true);
    this.loadAgentManagementData();
  }

  closeAgentsDialog(): void {
    if (this.agentSubmitting() || this.agentStatusSubmitting()) {
      return;
    }
    this.agentsDialogOpen.set(false);
    this.agentError.set(null);
    this.agentStatusCandidate.set(null);
  }

  submitCreateAgent(): void {
    this.createAgentForm.markAllAsTouched();
    if (this.createAgentForm.invalid || this.agentSubmitting()) {
      return;
    }

    const teamCode = this.createAgentForm.controls.teamCode.value;
    if (!teamCode) {
      return;
    }

    const request: CreateAgentRequest = {
      name: this.createAgentForm.controls.name.value.trim(),
      teamCode,
    };

    this.agentSubmitting.set(true);
    this.agentError.set(null);

    this.agentApi
      .create(request)
      .pipe(finalize(() => this.agentSubmitting.set(false)))
      .subscribe({
        next: (agent) => {
          this.createAgentForm.reset({ name: '', teamCode: null });
          this.operationMessage.set({
            type: 'success',
            text: `${agent.name} foi cadastrado no ${agent.team.name}.`,
          });
          this.loadAgentManagementData(false);
          this.refreshAll();
        },
        error: (error: unknown) => {
          this.agentError.set(
            this.extractApiError(error, 'Não foi possível cadastrar o atendente.'),
          );
        },
      });
  }

  askToChangeAgentStatus(agent: Agent): void {
    if (this.agentStatusSubmitting()) {
      return;
    }

    this.agentError.set(null);
    this.agentStatusCandidate.set({
      agent,
      targetActive: !agent.active,
      activeAttendances: this.agentLoadFor(agent.id)?.activeAttendances ?? 0,
    });
  }

  cancelAgentStatusChange(): void {
    if (this.agentStatusSubmitting()) {
      return;
    }
    this.agentStatusCandidate.set(null);
  }

  confirmAgentStatusChange(): void {
    const change = this.agentStatusCandidate();
    if (!change || this.agentStatusSubmitting()) {
      return;
    }

    this.agentStatusSubmitting.set(true);
    this.agentError.set(null);

    this.agentApi
      .updateStatus(change.agent.id, { active: change.targetActive })
      .pipe(finalize(() => this.agentStatusSubmitting.set(false)))
      .subscribe({
        next: (updatedAgent) => {
          this.agentStatusCandidate.set(null);
          this.operationMessage.set({
            type: 'success',
            text: `Status de ${updatedAgent.name} alterado para ${updatedAgent.active ? 'ativo' : 'inativo'}.`,
          });
          this.loadAgentManagementData(false);
          this.refreshAll();
        },
        error: (error: unknown) => {
          this.agentStatusCandidate.set(null);
          this.agentError.set(
            this.extractApiError(error, 'Não foi possível alterar o status do atendente.'),
          );
        },
      });
  }

  agentLoadFor(agentId: number): AgentDashboard | undefined {
    return this.summary()?.agents.find((agent) => agent.id === agentId);
  }

  askToComplete(attendance: Attendance): void {
    if (attendance.status !== 'IN_PROGRESS') {
      return;
    }
    this.completionError.set(null);
    this.completionCandidate.set(attendance);
  }

  cancelCompletion(): void {
    if (this.completionSubmitting()) {
      return;
    }
    this.completionCandidate.set(null);
    this.completionError.set(null);
  }

  confirmCompletion(): void {
    const attendance = this.completionCandidate();
    if (!attendance || this.completionSubmitting()) {
      return;
    }

    this.completionSubmitting.set(true);
    this.completionError.set(null);

    this.attendanceApi
      .complete(attendance.id)
      .pipe(finalize(() => this.completionSubmitting.set(false)))
      .subscribe({
        next: (completed) => {
          this.completionCandidate.set(null);
          this.operationMessage.set({
            type: 'success',
            text: `Atendimento #${completed.id} concluído. A fila do time foi redistribuída.`,
          });
          this.refreshAll();
        },
        error: (error: unknown) => {
          this.completionError.set(
            this.extractApiError(error, 'Não foi possível concluir o atendimento.'),
          );
        },
      });
  }

  dismissOperationMessage(): void {
    this.operationMessage.set(null);
  }

  setStatusFilter(event: Event): void {
    this.statusFilter.set(this.selectValue(event) as AttendanceStatus | '');
    this.applyFilters();
  }

  setTeamFilter(event: Event): void {
    this.teamFilter.set(this.selectValue(event) as TeamCode | '');
    this.applyFilters();
  }

  setSubjectFilter(event: Event): void {
    this.subjectFilter.set(this.selectValue(event) as AttendanceSubject | '');
    this.applyFilters();
  }

  setPageSize(event: Event): void {
    this.pageSize.set(Number(this.selectValue(event)));
    this.applyFilters();
  }

  clearFilters(): void {
    this.statusFilter.set('');
    this.teamFilter.set('');
    this.subjectFilter.set('');
    this.applyFilters();
  }

  previousPage(): void {
    if (this.page() === 0) {
      return;
    }
    this.page.update((current) => current - 1);
    this.loadAttendances();
  }

  nextPage(): void {
    const currentPage = this.attendances();
    if (!currentPage || currentPage.last) {
      return;
    }
    this.page.update((current) => current + 1);
    this.loadAttendances();
  }

  statusLabel(status: AttendanceStatus): string {
    return this.statusOptions.find((item) => item.value === status)?.label ?? status;
  }

  subjectLabel(subject: AttendanceSubject): string {
    return this.subjectOptions.find((item) => item.value === subject)?.label ?? subject;
  }

  teamLabel(teamCode: TeamCode): string {
    return this.teamOptions.find((item) => item.value === teamCode)?.label ?? teamCode;
  }

  eventLabel(reason: DashboardChangeReason | null): string {
    const labels: Record<DashboardChangeReason, string> = {
      INITIAL_SNAPSHOT: 'Dados iniciais recebidos',
      ATTENDANCE_CREATED: 'Novo atendimento recebido',
      ATTENDANCE_COMPLETED: 'Atendimento concluído',
      AGENT_CREATED: 'Atendente cadastrado',
      AGENT_STATUS_UPDATED: 'Status de atendente alterado',
    };

    return reason ? labels[reason] : 'Aguardando atualizações';
  }

  formatDuration(seconds: number | null): string {
    if (seconds === null) {
      return 'Sem dados';
    }
    if (seconds < 60) {
      return `${seconds}s`;
    }

    const hours = Math.floor(seconds / 3600);
    const minutes = Math.floor((seconds % 3600) / 60);

    if (hours === 0) {
      return `${minutes}min`;
    }

    return minutes === 0 ? `${hours}h` : `${hours}h ${minutes}min`;
  }

  occupancyClass(rate: number): string {
    if (rate >= 85) {
      return 'occupancy-high';
    }
    if (rate >= 60) {
      return 'occupancy-medium';
    }
    return 'occupancy-low';
  }

  teamHasCapacityAlert(team: TeamDashboard): boolean {
    return team.capacity === 0 && team.inProgress > 0;
  }

  teamOccupancyLabel(team: TeamDashboard): string {
    return this.teamHasCapacityAlert(team) ? 'Sem capacidade ativa' : `${team.occupancyRate.toFixed(0)}%`;
  }

  teamOccupancyWidth(team: TeamDashboard): number {
    return this.teamHasCapacityAlert(team) ? 100 : team.occupancyRate;
  }

  teamOccupancyClass(team: TeamDashboard): string {
    return this.teamHasCapacityAlert(team) ? 'occupancy-high' : this.occupancyClass(team.occupancyRate);
  }

  private applyFilters(): void {
    this.page.set(0);
    this.loadAttendances();
  }

  private loadSummary(): void {
    this.summaryLoading.set(true);
    this.dashboardApi
      .getSummary()
      .pipe(finalize(() => this.summaryLoading.set(false)))
      .subscribe({
        next: (summary) => this.summary.set(summary),
        error: () => this.errorMessage.set('Não foi possível carregar o resumo do dashboard.'),
      });
  }

  private loadAttendances(): void {
    this.attendancesLoading.set(true);
    this.attendanceApi
      .search({
        status: this.statusFilter() || undefined,
        teamCode: this.teamFilter() || undefined,
        subject: this.subjectFilter() || undefined,
        page: this.page(),
        size: this.pageSize(),
        direction: 'DESC',
      })
      .pipe(finalize(() => this.attendancesLoading.set(false)))
      .subscribe({
        next: (page) => this.attendances.set(page),
        error: () => this.errorMessage.set('Não foi possível carregar os atendimentos.'),
      });
  }

  private loadAgentManagementData(showLoading = true): void {
    if (showLoading) {
      this.agentsLoading.set(true);
    }
    this.agentError.set(null);

    forkJoin({
      agents: this.agentApi.getAll(),
      teams: this.teamApi.getAll(),
    })
      .pipe(finalize(() => this.agentsLoading.set(false)))
      .subscribe({
        next: ({ agents, teams }) => {
          this.managedAgents.set(agents);
          this.availableTeams.set(teams);
        },
        error: (error: unknown) => {
          this.agentError.set(
            this.extractApiError(error, 'Não foi possível carregar os atendentes.'),
          );
        },
      });
  }

  private connectToEvents(): void {
    this.dashboardApi
      .streamUpdates()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((notification) => {
        if (notification.type === 'open') {
          this.connectionState.set('connected');
          return;
        }

        if (notification.type === 'error') {
          this.connectionState.set('reconnecting');
          return;
        }

        this.connectionState.set('connected');
        this.lastEvent.set(notification.event.reason);
        this.summary.set(notification.event.summary);
        this.loadAttendances();

        if (
          this.agentsDialogOpen() &&
          (notification.event.reason === 'AGENT_CREATED' ||
            notification.event.reason === 'AGENT_STATUS_UPDATED')
        ) {
          this.loadAgentManagementData(false);
        }
      });
  }

  private extractApiError(error: unknown, fallback: string): string {
    if (!(error instanceof HttpErrorResponse)) {
      return fallback;
    }

    const response = error.error as Partial<ApiErrorResponse> | null;
    if (response?.fieldErrors && Object.keys(response.fieldErrors).length > 0) {
      return Object.values(response.fieldErrors).join(' ');
    }

    return response?.message || fallback;
  }

  private selectValue(event: Event): string {
    return (event.target as HTMLSelectElement).value;
  }
}
