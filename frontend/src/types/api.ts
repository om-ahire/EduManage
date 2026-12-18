export type Role = 'ADMIN' | 'TRAINER' | 'STUDENT';
export type BatchStatus = 'UPCOMING' | 'ACTIVE' | 'COMPLETED';
export type EnrollmentStatus = 'ACTIVE' | 'DROPPED' | 'COMPLETED';
export type AttendanceStatus = 'PRESENT' | 'ABSENT' | 'LATE' | 'EXCUSED';
export type ReportPeriod = 'SESSION' | 'WEEKLY' | 'MONTHLY' | 'CUSTOM';
export type TaskType = 'ASSIGNMENT' | 'PROJECT' | 'EXAM';
export type SubmissionStatus = 'SUBMITTED' | 'LATE' | 'GRADED';

export interface AuthUser {
  id: number;
  fullName: string;
  email: string;
  role: Role;
  phone?: string | null;
  specialization?: string | null;
  enrollmentNumber?: string | null;
}

export interface AuthResponse {
  token: string;
  user: AuthUser;
}

export interface UserResponse {
  id: number;
  fullName: string;
  email: string;
  role: Role;
  phone?: string | null;
  specialization?: string | null;
  enrollmentNumber?: string | null;
  active: boolean;
  createdAt: string;
}

export interface CourseResponse {
  id: number;
  code: string;
  title: string;
  description?: string | null;
  durationWeeks: number;
  active: boolean;
  createdAt: string;
}

export interface BatchResponse {
  id: number;
  name: string;
  courseId: number;
  courseCode: string;
  courseTitle: string;
  trainerId: number;
  trainerName: string;
  trainerEmail: string;
  scheduleDays: string;
  startTime: string;
  endTime: string;
  startDate: string;
  endDate: string;
  maxCapacity: number;
  enrolledCount: number;
  status: BatchStatus;
}

export interface EnrollmentResponse {
  enrollmentId: number;
  studentId: number;
  studentName: string;
  studentEmail: string;
  enrollmentNumber?: string | null;
  status: EnrollmentStatus;
  enrolledAt: string;
}

export interface BatchDetailResponse {
  batch: BatchResponse;
  roster: EnrollmentResponse[];
}

export interface AttendanceRecordResponse {
  id: number;
  batchId: number;
  batchName: string;
  studentId: number;
  studentName: string;
  enrollmentNumber?: string | null;
  sessionDate: string;
  status: AttendanceStatus;
  remarks?: string | null;
  markedByName: string;
  markedAt: string;
}

export interface StudentAttendanceSummary {
  studentId: number;
  studentName: string;
  enrollmentNumber?: string | null;
  totalRecords: number;
  presentCount: number;
  lateCount: number;
  absentCount: number;
  excusedCount: number;
  attendancePercentage: number;
}

export interface SessionAttendanceSummary {
  sessionDate: string;
  batchId: number;
  batchName: string;
  totalMarked: number;
  presentCount: number;
  lateCount: number;
  absentCount: number;
  excusedCount: number;
  attendancePercentage: number;
}

export interface AttendanceReportResponse {
  startDate?: string | null;
  endDate?: string | null;
  totalRecords: number;
  presentCount: number;
  lateCount: number;
  absentCount: number;
  excusedCount: number;
  overallAttendancePercentage: number;
  studentSummaries: StudentAttendanceSummary[];
  sessionSummaries: SessionAttendanceSummary[];
  records: AttendanceRecordResponse[];
}

export interface TaskResponse {
  id: number;
  batchId: number;
  batchName: string;
  courseTitle: string;
  title: string;
  description: string;
  taskType: TaskType;
  dueDate: string;
  maxScore: number;
  createdByName: string;
  submissionCount: number;
  createdAt: string;
}

export interface TaskSubmissionResponse {
  id: number;
  taskId: number;
  taskTitle: string;
  taskMaxScore: number;
  batchId: number;
  batchName: string;
  studentId: number;
  studentName: string;
  enrollmentNumber?: string | null;
  submissionText: string;
  attachmentUrl?: string | null;
  submittedAt: string;
  status: SubmissionStatus;
  score?: number | null;
  feedback?: string | null;
  gradedByName?: string | null;
  gradedAt?: string | null;
}

export interface StudentTaskViewResponse {
  task: TaskResponse;
  mySubmission?: TaskSubmissionResponse | null;
}

export interface AdminDashboardResponse {
  totalTrainers: number;
  activeTrainers: number;
  totalStudents: number;
  activeStudents: number;
  totalCourses: number;
  totalBatches: number;
  activeBatches: number;
  totalTasks: number;
  totalSubmissions: number;
  pendingGradingCount: number;
  overallAttendancePercentage: number;
  recentBatches: BatchResponse[];
}

export interface TrainerDashboardResponse {
  assignedBatchesCount: number;
  totalStudentsAcrossBatches: number;
  totalTasksCreated: number;
  pendingGradingCount: number;
  batchAttendancePercentage: number;
  assignedBatches: BatchResponse[];
}

export interface StudentDashboardResponse {
  enrolledBatchesCount: number;
  totalAssignedTasks: number;
  submittedTasksCount: number;
  gradedTasksCount: number;
  pendingTasksCount: number;
  attendancePercentage: number;
  enrolledBatches: BatchResponse[];
}
