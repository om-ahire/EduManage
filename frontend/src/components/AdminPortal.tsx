import React, { useEffect, useMemo, useState } from 'react';
import {
  BookOpen,
  CalendarCheck,
  ClipboardList,
  LayoutDashboard,
  Layers,
  Plus,
  Trash2,
  UserPlus,
  Users,
} from 'lucide-react';
import { adminApi } from '../api/client';
import type {
  AdminDashboardResponse,
  BatchDetailResponse,
  BatchResponse,
  BatchStatus,
  CourseResponse,
  EnrollmentStatus,
  Role,
  TaskResponse,
  TaskSubmissionResponse,
  UserResponse,
} from '../types/api';
import { AttendanceReportPanel } from './AttendanceReportPanel';
import { Layout, type NavItem } from './Layout';
import { StatusBadge } from './StatusBadge';

const NAV_ITEMS: NavItem[] = [
  { id: 'dashboard', label: 'Dashboard', icon: <LayoutDashboard size={18} /> },
  { id: 'users', label: 'Users & Roles', icon: <Users size={18} /> },
  { id: 'courses', label: 'Courses & Batches', icon: <BookOpen size={18} /> },
  { id: 'allocation', label: 'Batch Allocation', icon: <Layers size={18} /> },
  { id: 'attendance', label: 'Attendance Reports', icon: <CalendarCheck size={18} /> },
  { id: 'tasks', label: 'Tasks Overview', icon: <ClipboardList size={18} /> },
];

export function AdminPortal() {
  const [tab, setTab] = useState('dashboard');
  const [dashboard, setDashboard] = useState<AdminDashboardResponse | null>(null);
  const [users, setUsers] = useState<UserResponse[]>([]);
  const [courses, setCourses] = useState<CourseResponse[]>([]);
  const [batches, setBatches] = useState<BatchResponse[]>([]);
  const [tasks, setTasks] = useState<TaskResponse[]>([]);
  const [roleFilter, setRoleFilter] = useState<string>('ALL');

  const [selectedBatchId, setSelectedBatchId] = useState<number | null>(null);
  const [batchDetail, setBatchDetail] = useState<BatchDetailResponse | null>(null);
  const [allocStudentId, setAllocStudentId] = useState<string>('');

  const [inspectTask, setInspectTask] = useState<TaskResponse | null>(null);
  const [taskSubmissions, setTaskSubmissions] = useState<TaskSubmissionResponse[]>([]);

  const [banner, setBanner] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  // Forms
  const [userForm, setUserForm] = useState({
    fullName: '',
    email: '',
    password: '',
    role: 'STUDENT' as Role,
    phone: '',
    specialization: '',
    enrollmentNumber: '',
  });
  const [editingUser, setEditingUser] = useState<UserResponse | null>(null);

  const [courseForm, setCourseForm] = useState({
    code: '',
    title: '',
    description: '',
    durationWeeks: 12,
  });

  const [batchForm, setBatchForm] = useState({
    name: '',
    courseId: '',
    trainerId: '',
    scheduleDays: 'Mon, Wed, Fri',
    startTime: '09:30',
    endTime: '12:00',
    startDate: new Date().toISOString().slice(0, 10),
    endDate: new Date(Date.now() + 84 * 86400000).toISOString().slice(0, 10),
    maxCapacity: 25,
    status: 'ACTIVE' as BatchStatus,
  });

  const loadAll = async () => {
    try {
      const [d, u, c, b, t] = await Promise.all([
        adminApi.dashboard(),
        adminApi.listUsers(),
        adminApi.listCourses(),
        adminApi.listBatches(),
        adminApi.listAllTasks(),
      ]);
      setDashboard(d);
      setUsers(u);
      setCourses(c);
      setBatches(b);
      setTasks(t);
      if (b.length > 0 && !selectedBatchId) {
        setSelectedBatchId(b[0].id);
      }
      if (c.length > 0 && !batchForm.courseId) {
        setBatchForm((prev) => ({ ...prev, courseId: String(c[0].id) }));
      }
      const trainersList = u.filter((usr) => usr.role === 'TRAINER' && usr.active);
      if (trainersList.length > 0 && !batchForm.trainerId) {
        setBatchForm((prev) => ({ ...prev, trainerId: String(trainersList[0].id) }));
      }
    } catch (err) {
      setBanner({ type: 'error', text: err instanceof Error ? err.message : 'Failed to load admin data' });
    }
  };

  useEffect(() => {
    void loadAll();
  }, []);

  useEffect(() => {
    if (!selectedBatchId) {
      setBatchDetail(null);
      return;
    }
    adminApi
      .getBatchDetail(selectedBatchId)
      .then(setBatchDetail)
      .catch((err) => setBanner({ type: 'error', text: err.message }));
  }, [selectedBatchId]);

  const trainers = useMemo(() => users.filter((u) => u.role === 'TRAINER'), [users]);
  const students = useMemo(() => users.filter((u) => u.role === 'STUDENT'), [users]);
  const filteredUsers = useMemo(
    () => (roleFilter === 'ALL' ? users : users.filter((u) => u.role === roleFilter)),
    [users, roleFilter]
  );

  const notify = (type: 'success' | 'error', text: string) => setBanner({ type, text });

  const handleSaveUser = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      if (editingUser) {
        await adminApi.updateUser(editingUser.id, {
          fullName: userForm.fullName,
          email: userForm.email,
          password: userForm.password || undefined,
          phone: userForm.phone || undefined,
          specialization: userForm.specialization || undefined,
          enrollmentNumber: userForm.enrollmentNumber || undefined,
          active: editingUser.active,
        });
        notify('success', `Updated ${userForm.fullName}`);
        setEditingUser(null);
      } else {
        await adminApi.createUser({
          ...userForm,
          phone: userForm.phone || undefined,
          specialization: userForm.specialization || undefined,
          enrollmentNumber: userForm.enrollmentNumber || undefined,
        });
        notify('success', `Created ${userForm.role.toLowerCase()} ${userForm.fullName}`);
      }
      setUserForm({
        fullName: '',
        email: '',
        password: '',
        role: 'STUDENT',
        phone: '',
        specialization: '',
        enrollmentNumber: '',
      });
      await loadAll();
    } catch (err) {
      notify('error', err instanceof Error ? err.message : 'Failed to save user');
    }
  };

  const handleToggleUserActive = async (u: UserResponse) => {
    try {
      await adminApi.updateUser(u.id, {
        fullName: u.fullName,
        email: u.email,
        phone: u.phone ?? undefined,
        specialization: u.specialization ?? undefined,
        enrollmentNumber: u.enrollmentNumber ?? undefined,
        active: !u.active,
      });
      notify('success', `${u.fullName} marked ${!u.active ? 'active' : 'inactive'}`);
      await loadAll();
    } catch (err) {
      notify('error', err instanceof Error ? err.message : 'Failed to update status');
    }
  };

  const handleDeleteUser = async (u: UserResponse) => {
    try {
      await adminApi.deleteUser(u.id);
      notify('success', `Deleted ${u.fullName}`);
      await loadAll();
    } catch (err) {
      notify('error', err instanceof Error ? err.message : 'Cannot delete user');
    }
  };

  const handleCreateCourse = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await adminApi.createCourse(courseForm);
      setCourseForm({ code: '', title: '', description: '', durationWeeks: 12 });
      notify('success', 'Course created');
      await loadAll();
    } catch (err) {
      notify('error', err instanceof Error ? err.message : 'Failed to create course');
    }
  };

  const handleCreateBatch = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await adminApi.createBatch({
        name: batchForm.name,
        courseId: Number(batchForm.courseId),
        trainerId: Number(batchForm.trainerId),
        scheduleDays: batchForm.scheduleDays,
        startTime: `${batchForm.startTime}:00`,
        endTime: `${batchForm.endTime}:00`,
        startDate: batchForm.startDate,
        endDate: batchForm.endDate,
        maxCapacity: Number(batchForm.maxCapacity),
        status: batchForm.status,
      });
      setBatchForm((prev) => ({ ...prev, name: '' }));
      notify('success', 'Batch created');
      await loadAll();
    } catch (err) {
      notify('error', err instanceof Error ? err.message : 'Failed to create batch');
    }
  };

  const handleAllocateStudent = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedBatchId || !allocStudentId) return;
    try {
      await adminApi.allocateStudent(selectedBatchId, Number(allocStudentId));
      setAllocStudentId('');
      notify('success', 'Student allocated to batch');
      const detail = await adminApi.getBatchDetail(selectedBatchId);
      setBatchDetail(detail);
      await loadAll();
    } catch (err) {
      notify('error', err instanceof Error ? err.message : 'Allocation failed');
    }
  };

  const handleEnrollmentStatus = async (studentId: number, status: EnrollmentStatus) => {
    if (!selectedBatchId) return;
    try {
      await adminApi.updateEnrollmentStatus(selectedBatchId, studentId, status);
      setBatchDetail(await adminApi.getBatchDetail(selectedBatchId));
      await loadAll();
    } catch (err) {
      notify('error', err instanceof Error ? err.message : 'Failed to update enrollment');
    }
  };

  const handleRemoveStudent = async (studentId: number) => {
    if (!selectedBatchId) return;
    try {
      await adminApi.removeStudent(selectedBatchId, studentId);
      setBatchDetail(await adminApi.getBatchDetail(selectedBatchId));
      await loadAll();
    } catch (err) {
      notify('error', err instanceof Error ? err.message : 'Failed to remove student');
    }
  };

  const openTaskSubmissions = async (t: TaskResponse) => {
    setInspectTask(t);
    try {
      setTaskSubmissions(await adminApi.listTaskSubmissions(t.id));
    } catch (err) {
      notify('error', err instanceof Error ? err.message : 'Failed to load submissions');
    }
  };

  return (
    <Layout title="Administrator Console" navItems={NAV_ITEMS} activeTab={tab} onTabChange={setTab}>
      {banner && (
        <div className={`alert ${banner.type === 'error' ? 'alert-error' : 'alert-success'}`}>
          <span>{banner.text}</span>
          <button type="button" className="btn btn-sm btn-secondary" onClick={() => setBanner(null)}>
            Dismiss
          </button>
        </div>
      )}

      {tab === 'dashboard' && dashboard && (
        <>
          <div className="kpi-grid">
            <div className="kpi-card">
              <div>
                <div className="kpi-label">Trainers</div>
                <div className="kpi-value">{dashboard.totalTrainers}</div>
                <div className="kpi-sub">{dashboard.activeTrainers} active</div>
              </div>
              <div className="kpi-icon"><Users size={20} /></div>
            </div>
            <div className="kpi-card">
              <div>
                <div className="kpi-label">Students</div>
                <div className="kpi-value">{dashboard.totalStudents}</div>
                <div className="kpi-sub">{dashboard.activeStudents} active</div>
              </div>
              <div className="kpi-icon"><UserPlus size={20} /></div>
            </div>
            <div className="kpi-card">
              <div>
                <div className="kpi-label">Active Batches</div>
                <div className="kpi-value">{dashboard.activeBatches}</div>
                <div className="kpi-sub">{dashboard.totalCourses} courses offered</div>
              </div>
              <div className="kpi-icon"><Layers size={20} /></div>
            </div>
            <div className="kpi-card">
              <div>
                <div className="kpi-label">Attendance Rate</div>
                <div className="kpi-value">{dashboard.overallAttendancePercentage}%</div>
                <div className="kpi-sub">{dashboard.pendingGradingCount} submissions pending grade</div>
              </div>
              <div className="kpi-icon"><CalendarCheck size={20} /></div>
            </div>
          </div>

          <div className="card">
            <div className="card-header">
              <h3 className="card-title">Recent Batches</h3>
              <button type="button" className="btn btn-primary btn-sm" onClick={() => setTab('allocation')}>
                Manage Allocations
              </button>
            </div>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Batch</th>
                    <th>Course</th>
                    <th>Trainer</th>
                    <th>Schedule</th>
                    <th>Enrollment</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  {dashboard.recentBatches.map((b) => (
                    <tr key={b.id}>
                      <td><strong>{b.name}</strong></td>
                      <td>{b.courseCode} — {b.courseTitle}</td>
                      <td>{b.trainerName}</td>
                      <td className="muted">{b.scheduleDays} • {b.startTime.slice(0, 5)}–{b.endTime.slice(0, 5)}</td>
                      <td>{b.enrolledCount} / {b.maxCapacity}</td>
                      <td><StatusBadge value={b.status} /></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </>
      )}

      {tab === 'users' && (
        <>
          <div className="card">
            <div className="card-header">
              <h3 className="card-title">{editingUser ? `Edit User: ${editingUser.fullName}` : 'Add New User'}</h3>
              {editingUser && (
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={() => {
                    setEditingUser(null);
                    setUserForm({
                      fullName: '',
                      email: '',
                      password: '',
                      role: 'STUDENT',
                      phone: '',
                      specialization: '',
                      enrollmentNumber: '',
                    });
                  }}
                >
                  Cancel Edit
                </button>
              )}
            </div>
            <form onSubmit={handleSaveUser} style={{ display: 'grid', gap: '1rem' }}>
              <div className="form-grid">
                <div className="field">
                  <label>Full Name</label>
                  <input
                    className="input"
                    required
                    value={userForm.fullName}
                    onChange={(e) => setUserForm({ ...userForm, fullName: e.target.value })}
                  />
                </div>
                <div className="field">
                  <label>Email</label>
                  <input
                    className="input"
                    type="email"
                    required
                    value={userForm.email}
                    onChange={(e) => setUserForm({ ...userForm, email: e.target.value })}
                  />
                </div>
                <div className="field">
                  <label>{editingUser ? 'New Password (optional)' : 'Password'}</label>
                  <input
                    className="input"
                    type="password"
                    required={!editingUser}
                    minLength={6}
                    value={userForm.password}
                    onChange={(e) => setUserForm({ ...userForm, password: e.target.value })}
                  />
                </div>
                <div className="field">
                  <label>Role</label>
                  <select
                    className="select"
                    disabled={Boolean(editingUser)}
                    value={userForm.role}
                    onChange={(e) => setUserForm({ ...userForm, role: e.target.value as Role })}
                  >
                    <option value="STUDENT">Student</option>
                    <option value="TRAINER">Trainer</option>
                    <option value="ADMIN">Admin</option>
                  </select>
                </div>
                <div className="field">
                  <label>Phone</label>
                  <input
                    className="input"
                    value={userForm.phone}
                    onChange={(e) => setUserForm({ ...userForm, phone: e.target.value })}
                  />
                </div>
                {userForm.role === 'TRAINER' ? (
                  <div className="field">
                    <label>Specialization</label>
                    <input
                      className="input"
                      value={userForm.specialization}
                      onChange={(e) => setUserForm({ ...userForm, specialization: e.target.value })}
                    />
                  </div>
                ) : (
                  <div className="field">
                    <label>Enrollment # (auto if blank)</label>
                    <input
                      className="input"
                      value={userForm.enrollmentNumber}
                      onChange={(e) => setUserForm({ ...userForm, enrollmentNumber: e.target.value })}
                    />
                  </div>
                )}
              </div>
              <div>
                <button type="submit" className="btn btn-primary">
                  <Plus size={16} />
                  {editingUser ? 'Update User' : 'Create User'}
                </button>
              </div>
            </form>
          </div>

          <div className="card">
            <div className="card-header">
              <h3 className="card-title">Institute Users ({filteredUsers.length})</h3>
              <div className="pill-tabs">
                {['ALL', 'TRAINER', 'STUDENT', 'ADMIN'].map((r) => (
                  <button
                    key={r}
                    type="button"
                    className={`pill-tab ${roleFilter === r ? 'active' : ''}`}
                    onClick={() => setRoleFilter(r)}
                  >
                    {r}
                  </button>
                ))}
              </div>
            </div>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Name</th>
                    <th>Email</th>
                    <th>Role</th>
                    <th>Details</th>
                    <th>Status</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {filteredUsers.map((u) => (
                    <tr key={u.id}>
                      <td><strong>{u.fullName}</strong></td>
                      <td>{u.email}</td>
                      <td><StatusBadge value={u.role} /></td>
                      <td className="muted">
                        {u.specialization || u.enrollmentNumber || u.phone || '—'}
                      </td>
                      <td><StatusBadge value={u.active ? 'ACTIVE' : 'INACTIVE'} /></td>
                      <td>
                        <div className="row-actions">
                          <button
                            type="button"
                            className="btn btn-secondary btn-sm"
                            onClick={() => {
                              setEditingUser(u);
                              setUserForm({
                                fullName: u.fullName,
                                email: u.email,
                                password: '',
                                role: u.role,
                                phone: u.phone ?? '',
                                specialization: u.specialization ?? '',
                                enrollmentNumber: u.enrollmentNumber ?? '',
                              });
                            }}
                          >
                            Edit
                          </button>
                          <button
                            type="button"
                            className="btn btn-secondary btn-sm"
                            onClick={() => void handleToggleUserActive(u)}
                          >
                            {u.active ? 'Deactivate' : 'Activate'}
                          </button>
                          <button
                            type="button"
                            className="btn btn-danger btn-sm"
                            onClick={() => void handleDeleteUser(u)}
                          >
                            <Trash2 size={14} />
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </>
      )}

      {tab === 'courses' && (
        <div className="grid-2">
          <div className="card">
            <div className="card-header">
              <h3 className="card-title">Create Course</h3>
            </div>
            <form onSubmit={handleCreateCourse} style={{ display: 'grid', gap: '0.9rem' }}>
              <div className="form-grid">
                <div className="field">
                  <label>Course Code</label>
                  <input
                    className="input"
                    required
                    placeholder="e.g. PY-201"
                    value={courseForm.code}
                    onChange={(e) => setCourseForm({ ...courseForm, code: e.target.value })}
                  />
                </div>
                <div className="field">
                  <label>Duration (Weeks)</label>
                  <input
                    className="input"
                    type="number"
                    min={1}
                    required
                    value={courseForm.durationWeeks}
                    onChange={(e) => setCourseForm({ ...courseForm, durationWeeks: Number(e.target.value) })}
                  />
                </div>
              </div>
              <div className="field">
                <label>Title</label>
                <input
                  className="input"
                  required
                  value={courseForm.title}
                  onChange={(e) => setCourseForm({ ...courseForm, title: e.target.value })}
                />
              </div>
              <div className="field">
                <label>Description</label>
                <textarea
                  className="textarea"
                  value={courseForm.description}
                  onChange={(e) => setCourseForm({ ...courseForm, description: e.target.value })}
                />
              </div>
              <button type="submit" className="btn btn-primary">Create Course</button>
            </form>

            <div style={{ marginTop: '1.5rem' }}>
              <h4 style={{ margin: '0 0 0.65rem' }}>Courses ({courses.length})</h4>
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Code</th>
                      <th>Title</th>
                      <th>Weeks</th>
                    </tr>
                  </thead>
                  <tbody>
                    {courses.map((c) => (
                      <tr key={c.id}>
                        <td className="mono">{c.code}</td>
                        <td><strong>{c.title}</strong></td>
                        <td>{c.durationWeeks}w</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </div>

          <div className="card">
            <div className="card-header">
              <h3 className="card-title">Create Batch</h3>
            </div>
            <form onSubmit={handleCreateBatch} style={{ display: 'grid', gap: '0.9rem' }}>
              <div className="form-grid">
                <div className="field">
                  <label>Batch Name</label>
                  <input
                    className="input"
                    required
                    placeholder="e.g. FSJ-Weekend-2026"
                    value={batchForm.name}
                    onChange={(e) => setBatchForm({ ...batchForm, name: e.target.value })}
                  />
                </div>
                <div className="field">
                  <label>Course</label>
                  <select
                    className="select"
                    required
                    value={batchForm.courseId}
                    onChange={(e) => setBatchForm({ ...batchForm, courseId: e.target.value })}
                  >
                    {courses.map((c) => (
                      <option key={c.id} value={c.id}>{c.code} — {c.title}</option>
                    ))}
                  </select>
                </div>
                <div className="field">
                  <label>Trainer</label>
                  <select
                    className="select"
                    required
                    value={batchForm.trainerId}
                    onChange={(e) => setBatchForm({ ...batchForm, trainerId: e.target.value })}
                  >
                    {trainers.filter((t) => t.active).map((t) => (
                      <option key={t.id} value={t.id}>{t.fullName}</option>
                    ))}
                  </select>
                </div>
                <div className="field">
                  <label>Schedule Days</label>
                  <input
                    className="input"
                    required
                    value={batchForm.scheduleDays}
                    onChange={(e) => setBatchForm({ ...batchForm, scheduleDays: e.target.value })}
                  />
                </div>
                <div className="field">
                  <label>Start Time</label>
                  <input
                    className="input"
                    type="time"
                    required
                    value={batchForm.startTime}
                    onChange={(e) => setBatchForm({ ...batchForm, startTime: e.target.value })}
                  />
                </div>
                <div className="field">
                  <label>End Time</label>
                  <input
                    className="input"
                    type="time"
                    required
                    value={batchForm.endTime}
                    onChange={(e) => setBatchForm({ ...batchForm, endTime: e.target.value })}
                  />
                </div>
                <div className="field">
                  <label>Start Date</label>
                  <input
                    className="input"
                    type="date"
                    required
                    value={batchForm.startDate}
                    onChange={(e) => setBatchForm({ ...batchForm, startDate: e.target.value })}
                  />
                </div>
                <div className="field">
                  <label>End Date</label>
                  <input
                    className="input"
                    type="date"
                    required
                    value={batchForm.endDate}
                    onChange={(e) => setBatchForm({ ...batchForm, endDate: e.target.value })}
                  />
                </div>
                <div className="field">
                  <label>Max Capacity</label>
                  <input
                    className="input"
                    type="number"
                    min={1}
                    required
                    value={batchForm.maxCapacity}
                    onChange={(e) => setBatchForm({ ...batchForm, maxCapacity: Number(e.target.value) })}
                  />
                </div>
              </div>
              <button type="submit" className="btn btn-primary">Create Batch</button>
            </form>
          </div>
        </div>
      )}

      {tab === 'allocation' && (
        <div className="card">
          <div className="card-header">
            <h3 className="card-title">Batch Allocation &amp; Roster</h3>
            <select
              className="select"
              style={{ maxWidth: 340 }}
              value={selectedBatchId ?? ''}
              onChange={(e) => setSelectedBatchId(Number(e.target.value))}
            >
              {batches.map((b) => (
                <option key={b.id} value={b.id}>
                  {b.name} ({b.enrolledCount}/{b.maxCapacity}) — {b.trainerName}
                </option>
              ))}
            </select>
          </div>

          {batchDetail && (
            <div style={{ display: 'grid', gap: '1.25rem' }}>
              <div className="kpi-grid">
                <div className="kpi-card">
                  <div>
                    <div className="kpi-label">Course</div>
                    <div style={{ fontWeight: 700, marginTop: '0.35rem' }}>{batchDetail.batch.courseTitle}</div>
                    <div className="kpi-sub">{batchDetail.batch.courseCode}</div>
                  </div>
                </div>
                <div className="kpi-card">
                  <div>
                    <div className="kpi-label">Assigned Trainer</div>
                    <div style={{ fontWeight: 700, marginTop: '0.35rem' }}>{batchDetail.batch.trainerName}</div>
                    <div className="kpi-sub">{batchDetail.batch.scheduleDays} • {batchDetail.batch.startTime.slice(0, 5)}–{batchDetail.batch.endTime.slice(0, 5)}</div>
                  </div>
                </div>
                <div className="kpi-card">
                  <div>
                    <div className="kpi-label">Seats Occupied</div>
                    <div className="kpi-value">
                      {batchDetail.batch.enrolledCount} / {batchDetail.batch.maxCapacity}
                    </div>
                    <div className="kpi-sub"><StatusBadge value={batchDetail.batch.status} /></div>
                  </div>
                </div>
              </div>

              <form onSubmit={handleAllocateStudent} style={{ display: 'flex', gap: '0.75rem', flexWrap: 'wrap', alignItems: 'flex-end' }}>
                <div className="field" style={{ minWidth: 280, flex: 1 }}>
                  <label>Allocate Student to {batchDetail.batch.name}</label>
                  <select
                    className="select"
                    value={allocStudentId}
                    onChange={(e) => setAllocStudentId(e.target.value)}
                    required
                  >
                    <option value="">Select a student...</option>
                    {students
                      .filter((s) => s.active)
                      .map((s) => (
                        <option key={s.id} value={s.id}>
                          {s.fullName} ({s.enrollmentNumber ?? s.email})
                        </option>
                      ))}
                  </select>
                </div>
                <button type="submit" className="btn btn-primary">
                  <UserPlus size={16} />
                  Allocate Student
                </button>
              </form>

              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Student</th>
                      <th>Enrollment #</th>
                      <th>Email</th>
                      <th>Status</th>
                      <th>Actions</th>
                    </tr>
                  </thead>
                  <tbody>
                    {batchDetail.roster.map((r) => (
                      <tr key={r.enrollmentId}>
                        <td><strong>{r.studentName}</strong></td>
                        <td className="mono">{r.enrollmentNumber ?? '—'}</td>
                        <td>{r.studentEmail}</td>
                        <td><StatusBadge value={r.status} /></td>
                        <td>
                          <div className="row-actions">
                            <select
                              className="select"
                              style={{ width: 'auto', padding: '0.3rem 0.5rem', fontSize: '0.8rem' }}
                              value={r.status}
                              onChange={(e) => void handleEnrollmentStatus(r.studentId, e.target.value as EnrollmentStatus)}
                            >
                              <option value="ACTIVE">ACTIVE</option>
                              <option value="COMPLETED">COMPLETED</option>
                              <option value="DROPPED">DROPPED</option>
                            </select>
                            <button
                              type="button"
                              className="btn btn-danger btn-sm"
                              onClick={() => void handleRemoveStudent(r.studentId)}
                            >
                              Remove
                            </button>
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}
        </div>
      )}

      {tab === 'attendance' && (
        <AttendanceReportPanel
          title="Institution Attendance Analytics"
          batches={batches}
          fetchReport={adminApi.attendanceReport}
        />
      )}

      {tab === 'tasks' && (
        <div className="card">
          <div className="card-header">
            <h3 className="card-title">All Assigned Tasks ({tasks.length})</h3>
          </div>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Title</th>
                  <th>Batch</th>
                  <th>Type</th>
                  <th>Due Date</th>
                  <th>Max Score</th>
                  <th>Submissions</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                {tasks.map((t) => (
                  <tr key={t.id}>
                    <td><strong>{t.title}</strong></td>
                    <td>{t.batchName}</td>
                    <td><StatusBadge value={t.taskType} /></td>
                    <td className="mono">{t.dueDate.replace('T', ' ').slice(0, 16)}</td>
                    <td>{t.maxScore}</td>
                    <td>{t.submissionCount}</td>
                    <td>
                      <button
                        type="button"
                        className="btn btn-secondary btn-sm"
                        onClick={() => void openTaskSubmissions(t)}
                      >
                        View Submissions
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {inspectTask && (
        <div className="modal-backdrop" onClick={() => setInspectTask(null)}>
          <div className="modal" onClick={(e) => e.stopPropagation()}>
            <div className="card-header">
              <h3 className="card-title">Submissions — {inspectTask.title}</h3>
              <button type="button" className="btn btn-secondary btn-sm" onClick={() => setInspectTask(null)}>
                Close
              </button>
            </div>
            {taskSubmissions.length === 0 ? (
              <p className="muted">No student submissions yet.</p>
            ) : (
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Student</th>
                      <th>Status</th>
                      <th>Score</th>
                      <th>Feedback</th>
                    </tr>
                  </thead>
                  <tbody>
                    {taskSubmissions.map((s) => (
                      <tr key={s.id}>
                        <td><strong>{s.studentName}</strong></td>
                        <td><StatusBadge value={s.status} /></td>
                        <td>{s.score !== null && s.score !== undefined ? `${s.score}/${s.taskMaxScore}` : '—'}</td>
                        <td className="muted">{s.feedback ?? '—'}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </div>
      )}
    </Layout>
  );
}
