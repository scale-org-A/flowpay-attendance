export type TeamCode = 'CARDS' | 'LOANS' | 'OTHERS';

export interface Team {
  id: number;
  code: TeamCode;
  name: string;
}
