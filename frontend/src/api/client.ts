import type {
  AdminDashboardResponse,
  AttendanceRecordResponse,
  AttendanceReportResponse,
  AttendanceStatus,
  AuthResponse,
  AuthUser,
  BatchDetailResponse,
  BatchResponse,
  BatchStatus,
  CourseResponse,
  EnrollmentResponse,
  EnrollmentStatus,
  ReportPeriod,
  Role,
  StudentDashboardResponse,
  StudentTaskViewResponse,
  TaskResponse,
  TaskSubmissionResponse,
  TaskType,
  TrainerDashboardResponse,
  UserResponse,
} from '../types/api';

const API_BASE = import.meta.env.VITE_API_BASE_URL ?? '';
const TOKEN_KEY = 'edumanage_jwt';

export function getStoredToken(): string | null {
  return localStorage.getItem(TOKEN_KEY);
}

export function setStoredToken(token: string | null): void {
  if (token) {
    localStorage.setItem(TOKEN_KEY, token);
  } else {
    localStorage.removeItem(TOKEN_KEY);
  }
}

async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const token = getStoredToken();
  const headers = new Headers(options.headers);
  if (!headers.has('Content-Type') && options.body) {
    headers.set('Content-Type', 'application/json');
  }
  if (token) {
    headers.set('Authorization', `Bearer ${token}`);
  }

  const res = await fetch(`${API_BASE}${path}`, { ...options, headers });

  if (res.status === 204) {
    return undefined as T;
  }

  const text = await res.text();
  const data = text ? JSON.parse(text) : null;

  if (!res.ok) {
    const fieldDetails = data?.fieldErrors
      ? Object.entries(data.fieldErrors as Record<string, string>)
          .map(([k, v]) => `${k}: ${v}`)
          .join(', ')
      : '';
    const message = fieldDetails || data?.message || res.statusText || 'Request failed';
    throw new Error(message);
  }

  return data as T;
}

function buildQuery(params: Record<string, string | number | undefined | null>): string {
  const sp = new URLSearchParams();
  Object.entries(params).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== '') {
      sp.set(k, String(v));
    }
  });
  const qs = sp.toString();
  return qs ? `?${qs}` : '';
}

export const authApi = {
  login: (email: string, password: string) =>
    request<AuthResponse>('/api/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password }),
    }),
  me: () => request<AuthUser>('/api/auth/me'),
};

export const adminApi = {
  dashboard: () => request<AdminDashboardResponse>('/api/admin/dashboard'),
  listUsers: (role?: Role) => request<UserResponse[]>(`/api/admin/users${buildQuery({ role })}`),
  createUser: (payload: {
    fullName: string;
    email: string;
    password: string;
    role: Role;
    phone?: string;
    specialization?: string;
    enrollmentNumber?: string;
  }) =>
    request<UserResponse>('/api/admin/users', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  updateUser: (
    id: number,
    payload: {
      fullName: string;
      email: string;
      password?: string;
      phone?: string;
      specialization?: string;
      enrollmentNumber?: string;
      active?: boolean;
    }
  ) =>
    request<UserResponse>(`/api/admin/users/${id}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),
  deleteUser: (id: number) =>
    request<void>(`/api/admin/users/${id}`, { method: 'DELETE' }),

  listCourses: () => request<CourseResponse[]>('/api/admin/courses'),
  createCourse: (payload: {
    code: string;
    title: string;
    description?: string;
    durationWeeks: number;
    active?: boolean;
  }) =>
    request<CourseResponse>('/api/admin/courses', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  updateCourse: (
    id: number,
    payload: {
      code: string;
      title: string;
      description?: string;
      durationWeeks: number;
      active?: boolean;
    }
  ) =>
    request<CourseResponse>(`/api/admin/courses/${id}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),
  deleteCourse: (id: number) =>
    request<void>(`/api/admin/courses/${id}`, { method: 'DELETE' }),

  listBatches: () => request<BatchResponse[]>('/api/admin/batches'),
  getBatchDetail: (id: number) => request<BatchDetailResponse>(`/api/admin/batches/${id}`),
  createBatch: (payload: {
    name: string;
    courseId: number;
    trainerId: number;
    scheduleDays: string;
    startTime: string;
    endTime: string;
    startDate: string;
    endDate: string;
    maxCapacity: number;
    status: BatchStatus;
  }) =>
    request<BatchResponse>('/api/admin/batches', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  updateBatch: (
    id: number,
    payload: {
      name: string;
      courseId: number;
      trainerId: number;
      scheduleDays: string;
      startTime: string;
      endTime: string;
      startDate: string;
      endDate: string;
      maxCapacity: number;
      status: BatchStatus;
    }
  ) =>
    request<BatchResponse>(`/api/admin/batches/${id}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),
  deleteBatch: (id: number) =>
    request<void>(`/api/admin/batches/${id}`, { method: 'DELETE' }),

  allocateStudent: (batchId: number, studentId: number) =>
    request<EnrollmentResponse>(`/api/admin/batches/${batchId}/enrollments`, {
      method: 'POST',
      body: JSON.stringify({ studentId }),
    }),
  updateEnrollmentStatus: (batchId: number, studentId: number, status: EnrollmentStatus) =>
    request<EnrollmentResponse>(`/api/admin/batches/${batchId}/enrollments/${studentId}`, {
      method: 'PATCH',
      body: JSON.stringify({ status }),
    }),
  removeStudent: (batchId: number, studentId: number) =>
    request<void>(`/api/admin/batches/${batchId}/enrollments/${studentId}`, {
      method: 'DELETE',
    }),

  attendanceReport: (params: {
    batchId?: number;
    studentId?: number;
    period?: ReportPeriod;
    referenceDate?: string;
    startDate?: string;
    endDate?: string;
  }) => request<AttendanceReportResponse>(`/api/admin/attendance/report${buildQuery(params)}`),

  listAllTasks: () => request<TaskResponse[]>('/api/admin/tasks'),
  listTaskSubmissions: (taskId: number) =>
    request<TaskSubmissionResponse[]>(`/api/admin/tasks/${taskId}/submissions`),
};

export const trainerApi = {
  dashboard: () => request<TrainerDashboardResponse>('/api/trainer/dashboard'),
  listBatches: () => request<BatchResponse[]>('/api/trainer/batches'),
  getBatchDetail: (batchId: number) => request<BatchDetailResponse>(`/api/trainer/batches/${batchId}`),
  getSessionAttendance: (batchId: number, date: string) =>
    request<AttendanceRecordResponse[]>(`/api/trainer/attendance/session${buildQuery({ batchId, date })}`),
  markAttendance: (payload: {
    batchId: number;
    sessionDate: string;
    entries: { studentId: number; status: AttendanceStatus; remarks?: string }[];
  }) =>
    request<AttendanceRecordResponse[]>('/api/trainer/attendance/mark', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  attendanceReport: (params: {
    batchId?: number;
    studentId?: number;
    period?: ReportPeriod;
    referenceDate?: string;
    startDate?: string;
    endDate?: string;
  }) => request<AttendanceReportResponse>(`/api/trainer/attendance/report${buildQuery(params)}`),

  listTasks: () => request<TaskResponse[]>('/api/trainer/tasks'),
  createTask: (payload: {
    batchId: number;
    title: string;
    description: string;
    taskType: TaskType;
    dueDate: string;
    maxScore: number;
  }) =>
    request<TaskResponse>('/api/trainer/tasks', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  deleteTask: (taskId: number) =>
    request<void>(`/api/trainer/tasks/${taskId}`, { method: 'DELETE' }),
  listTaskSubmissions: (taskId: number) =>
    request<TaskSubmissionResponse[]>(`/api/trainer/tasks/${taskId}/submissions`),
  gradeSubmission: (submissionId: number, payload: { score: number; feedback?: string }) =>
    request<TaskSubmissionResponse>(`/api/trainer/submissions/${submissionId}/grade`, {
      method: 'PATCH',
      body: JSON.stringify(payload),
    }),
};

export const studentApi = {
  dashboard: () => request<StudentDashboardResponse>('/api/student/dashboard'),
  listBatches: () => request<BatchResponse[]>('/api/student/batches'),
  getBatchDetail: (batchId: number) => request<BatchDetailResponse>(`/api/student/batches/${batchId}`),
  attendanceReport: (params: {
    batchId?: number;
    period?: ReportPeriod;
    referenceDate?: string;
    startDate?: string;
    endDate?: string;
  }) => request<AttendanceReportResponse>(`/api/student/attendance/report${buildQuery(params)}`),
  listTasks: () => request<StudentTaskViewResponse[]>('/api/student/tasks'),
  submitTask: (taskId: number, payload: { submissionText: string; attachmentUrl?: string }) =>
    request<TaskSubmissionResponse>(`/api/student/tasks/${taskId}/submit`, {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
};
