import React, { useEffect, useState } from 'react';
import {
  CalendarCheck,
  CheckCircle2,
  ClipboardList,
  LayoutDashboard,
  Layers,
  Plus,
  Trash2,
} from 'lucide-react';
import { trainerApi } from '../api/client';
import type {
  AttendanceStatus,
  BatchDetailResponse,
  BatchResponse,
  TaskResponse,
  TaskSubmissionResponse,
  TaskType,
  TrainerDashboardResponse,
} from '../types/api';
import { AttendanceReportPanel } from './AttendanceReportPanel';
import { Layout, type NavItem } from './Layout';
import { StatusBadge } from './StatusBadge';

const NAV_ITEMS: NavItem[] = [
  { id: 'dashboard', label: 'Dashboard', icon: <LayoutDashboard size={18} /> },
  { id: 'batches', label: 'My Batches', icon: <Layers size={18} /> },
  { id: 'attendance', label: 'Attendance', icon: <CalendarCheck size={18} /> },
  { id: 'tasks', label: 'Tasks & Grading', icon: <ClipboardList size={18} /> },
];

export function TrainerPortal() {
  const [tab, setTab] = useState('dashboard');
  const [dashboard, setDashboard] = useState<TrainerDashboardResponse | null>(null);
  const [batches, setBatches] = useState<BatchResponse[]>([]);
  const [selectedBatchId, setSelectedBatchId] = useState<number | null>(null);
  const [batchDetail, setBatchDetail] = useState<BatchDetailResponse | null>(null);

  const [sessionDate, setSessionDate] = useState<string>(() => new Date().toISOString().slice(0, 10));
  const [attendanceDraft, setAttendanceDraft] = useState<
    Record<number, { status: AttendanceStatus; remarks: string }>
  >({});

  const [tasks, setTasks] = useState<TaskResponse[]>([]);
  const [taskForm, setTaskForm] = useState({
    batchId: '',
    title: '',
    description: '',
    taskType: 'ASSIGNMENT' as TaskType,
    dueDate: new Date(Date.now() + 5 * 86400000).toISOString().slice(0, 16),
    maxScore: 100,
  });

  const [gradingTask, setGradingTask] = useState<TaskResponse | null>(null);
  const [submissions, setSubmissions] = useState<TaskSubmissionResponse[]>([]);
  const [gradeInputs, setGradeInputs] = useState<Record<number, { score: string; feedback: string }>>({});

  const [banner, setBanner] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  const loadAll = async () => {
    try {
      const [d, b, t] = await Promise.all([
        trainerApi.dashboard(),
        trainerApi.listBatches(),
        trainerApi.listTasks(),
      ]);
      setDashboard(d);
      setBatches(b);
      setTasks(t);
      if (b.length > 0 && !selectedBatchId) {
        setSelectedBatchId(b[0].id);
      }
      if (b.length > 0 && !taskForm.batchId) {
        setTaskForm((prev) => ({ ...prev, batchId: String(b[0].id) }));
      }
    } catch (err) {
      setBanner({ type: 'error', text: err instanceof Error ? err.message : 'Failed to load trainer data' });
    }
  };

  useEffect(() => {
    void loadAll();
  }, []);

  useEffect(() => {
    if (!selectedBatchId) return;
    Promise.all([
      trainerApi.getBatchDetail(selectedBatchId),
      trainerApi.getSessionAttendance(selectedBatchId, sessionDate),
    ])
      .then(([detail, existing]) => {
        setBatchDetail(detail);
        const map: Record<number, { status: AttendanceStatus; remarks: string }> = {};
        const existingByStudent = new Map(existing.map((r) => [r.studentId, r]));
        detail.roster
          .filter((r) => r.status === 'ACTIVE')
          .forEach((student) => {
            const found = existingByStudent.get(student.studentId);
            map[student.studentId] = {
              status: found ? found.status : 'PRESENT',
              remarks: found?.remarks ?? '',
            };
          });
        setAttendanceDraft(map);
      })
      .catch((err) => setBanner({ type: 'error', text: err.message }));
  }, [selectedBatchId, sessionDate]);

  const handleSaveAttendance = async () => {
    if (!selectedBatchId || !batchDetail) return;
    const activeRoster = batchDetail.roster.filter((r) => r.status === 'ACTIVE');
    if (activeRoster.length === 0) {
      setBanner({ type: 'error', text: 'No active students enrolled in this batch' });
      return;
    }
    try {
      await trainerApi.markAttendance({
        batchId: selectedBatchId,
        sessionDate,
        entries: activeRoster.map((r) => ({
          studentId: r.studentId,
          status: attendanceDraft[r.studentId]?.status ?? 'PRESENT',
          remarks: attendanceDraft[r.studentId]?.remarks || undefined,
        })),
      });
      setBanner({ type: 'success', text: `Attendance saved for ${sessionDate}` });
      await loadAll();
    } catch (err) {
      setBanner({ type: 'error', text: err instanceof Error ? err.message : 'Failed to save attendance' });
    }
  };

  const handleCreateTask = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await trainerApi.createTask({
        batchId: Number(taskForm.batchId),
        title: taskForm.title,
        description: taskForm.description,
        taskType: taskForm.taskType,
        dueDate: `${taskForm.dueDate}:00`,
        maxScore: Number(taskForm.maxScore),
      });
      setTaskForm((prev) => ({ ...prev, title: '', description: '' }));
      setBanner({ type: 'success', text: 'Task assigned to batch' });
      await loadAll();
    } catch (err) {
      setBanner({ type: 'error', text: err instanceof Error ? err.message : 'Failed to create task' });
    }
  };

  const handleDeleteTask = async (taskId: number) => {
    try {
      await trainerApi.deleteTask(taskId);
      setBanner({ type: 'success', text: 'Task deleted' });
      await loadAll();
    } catch (err) {
      setBanner({ type: 'error', text: err instanceof Error ? err.message : 'Failed to delete task' });
    }
  };

  const openGradingModal = async (task: TaskResponse) => {
    setGradingTask(task);
    try {
      const list = await trainerApi.listTaskSubmissions(task.id);
      setSubmissions(list);
      const inputs: Record<number, { score: string; feedback: string }> = {};
      list.forEach((s) => {
        inputs[s.id] = {
          score: s.score !== null && s.score !== undefined ? String(s.score) : '',
          feedback: s.feedback ?? '',
        };
      });
      setGradeInputs(inputs);
    } catch (err) {
      setBanner({ type: 'error', text: err instanceof Error ? err.message : 'Failed to load submissions' });
    }
  };

  const handleGrade = async (submissionId: number) => {
    const entry = gradeInputs[submissionId];
    if (!entry || entry.score === '') return;
    try {
      await trainerApi.gradeSubmission(submissionId, {
        score: Number(entry.score),
        feedback: entry.feedback || undefined,
      });
      if (gradingTask) {
        setSubmissions(await trainerApi.listTaskSubmissions(gradingTask.id));
      }
      setBanner({ type: 'success', text: 'Submission graded' });
      await loadAll();
    } catch (err) {
      setBanner({ type: 'error', text: err instanceof Error ? err.message : 'Grading failed' });
    }
  };

  return (
    <Layout title="Trainer Workspace" navItems={NAV_ITEMS} activeTab={tab} onTabChange={setTab}>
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
                <div className="kpi-label">Assigned Batches</div>
                <div className="kpi-value">{dashboard.assignedBatchesCount}</div>
                <div className="kpi-sub">{dashboard.totalStudentsAcrossBatches} active students</div>
              </div>
              <div className="kpi-icon"><Layers size={20} /></div>
            </div>
            <div className="kpi-card">
              <div>
                <div className="kpi-label">Batch Attendance</div>
                <div className="kpi-value">{dashboard.batchAttendancePercentage}%</div>
                <div className="kpi-sub">Across your sessions</div>
              </div>
              <div className="kpi-icon"><CalendarCheck size={20} /></div>
            </div>
            <div className="kpi-card">
              <div>
                <div className="kpi-label">Assigned Tasks</div>
                <div className="kpi-value">{dashboard.totalTasksCreated}</div>
                <div className="kpi-sub">{dashboard.pendingGradingCount} pending grading</div>
              </div>
              <div className="kpi-icon"><ClipboardList size={20} /></div>
            </div>
          </div>

          <div className="card">
            <div className="card-header">
              <h3 className="card-title">My Assigned Batches</h3>
              <button type="button" className="btn btn-primary btn-sm" onClick={() => setTab('attendance')}>
                Mark Attendance
              </button>
            </div>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Batch</th>
                    <th>Course</th>
                    <th>Schedule</th>
                    <th>Students</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  {dashboard.assignedBatches.map((b) => (
                    <tr key={b.id}>
                      <td><strong>{b.name}</strong></td>
                      <td>{b.courseCode} — {b.courseTitle}</td>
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

      {tab === 'batches' && (
        <div className="card">
          <div className="card-header">
            <h3 className="card-title">Batch Roster &amp; Details</h3>
            <select
              className="select"
              style={{ maxWidth: 320 }}
              value={selectedBatchId ?? ''}
              onChange={(e) => setSelectedBatchId(Number(e.target.value))}
            >
              {batches.map((b) => (
                <option key={b.id} value={b.id}>{b.name} ({b.courseCode})</option>
              ))}
            </select>
          </div>

          {batchDetail && (
            <div style={{ display: 'grid', gap: '1rem' }}>
              <div className="muted">
                <strong>Course:</strong> {batchDetail.batch.courseTitle} &nbsp;|&nbsp;
                <strong>Schedule:</strong> {batchDetail.batch.scheduleDays} ({batchDetail.batch.startTime.slice(0, 5)}–{batchDetail.batch.endTime.slice(0, 5)})
              </div>
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Student</th>
                      <th>Enrollment #</th>
                      <th>Email</th>
                      <th>Status</th>
                    </tr>
                  </thead>
                  <tbody>
                    {batchDetail.roster.map((r) => (
                      <tr key={r.enrollmentId}>
                        <td><strong>{r.studentName}</strong></td>
                        <td className="mono">{r.enrollmentNumber ?? '—'}</td>
                        <td>{r.studentEmail}</td>
                        <td><StatusBadge value={r.status} /></td>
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
        <>
          <div className="card">
            <div className="card-header">
              <h3 className="card-title">Mark Session Attendance</h3>
              <button type="button" className="btn btn-primary" onClick={() => void handleSaveAttendance()}>
                <CheckCircle2 size={16} />
                Save Attendance
              </button>
            </div>

            <div className="form-grid" style={{ marginBottom: '1rem' }}>
              <div className="field">
                <label>Batch</label>
                <select
                  className="select"
                  value={selectedBatchId ?? ''}
                  onChange={(e) => setSelectedBatchId(Number(e.target.value))}
                >
                  {batches.map((b) => (
                    <option key={b.id} value={b.id}>{b.name} — {b.courseTitle}</option>
                  ))}
                </select>
              </div>
              <div className="field">
                <label>Session Date</label>
                <input
                  type="date"
                  className="input"
                  value={sessionDate}
                  onChange={(e) => setSessionDate(e.target.value)}
                />
              </div>
            </div>

            {batchDetail && (
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Student</th>
                      <th>Enrollment #</th>
                      <th>Status</th>
                      <th>Remarks</th>
                    </tr>
                  </thead>
                  <tbody>
                    {batchDetail.roster
                      .filter((r) => r.status === 'ACTIVE')
                      .map((r) => {
                        const draft = attendanceDraft[r.studentId] ?? { status: 'PRESENT', remarks: '' };
                        return (
                          <tr key={r.studentId}>
                            <td><strong>{r.studentName}</strong></td>
                            <td className="mono">{r.enrollmentNumber ?? '—'}</td>
                            <td>
                              <select
                                className="select"
                                style={{ width: 150 }}
                                value={draft.status}
                                onChange={(e) =>
                                  setAttendanceDraft((prev) => ({
                                    ...prev,
                                    [r.studentId]: { ...draft, status: e.target.value as AttendanceStatus },
                                  }))
                                }
                              >
                                <option value="PRESENT">PRESENT</option>
                                <option value="LATE">LATE</option>
                                <option value="ABSENT">ABSENT</option>
                                <option value="EXCUSED">EXCUSED</option>
                              </select>
                            </td>
                            <td>
                              <input
                                className="input"
                                placeholder="Optional remarks"
                                value={draft.remarks}
                                onChange={(e) =>
                                  setAttendanceDraft((prev) => ({
                                    ...prev,
                                    [r.studentId]: { ...draft, remarks: e.target.value },
                                  }))
                                }
                              />
                            </td>
                          </tr>
                        );
                      })}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          <AttendanceReportPanel
            title="Batch Attendance Reports"
            batches={batches}
            fetchReport={trainerApi.attendanceReport}
          />
        </>
      )}

      {tab === 'tasks' && (
        <>
          <div className="card">
            <div className="card-header">
              <h3 className="card-title">Assign New Task</h3>
            </div>
            <form onSubmit={handleCreateTask} style={{ display: 'grid', gap: '0.9rem' }}>
              <div className="form-grid">
                <div className="field">
                  <label>Batch</label>
                  <select
                    className="select"
                    required
                    value={taskForm.batchId}
                    onChange={(e) => setTaskForm({ ...taskForm, batchId: e.target.value })}
                  >
                    {batches.map((b) => (
                      <option key={b.id} value={b.id}>{b.name}</option>
                    ))}
                  </select>
                </div>
                <div className="field">
                  <label>Task Title</label>
                  <input
                    className="input"
                    required
                    value={taskForm.title}
                    onChange={(e) => setTaskForm({ ...taskForm, title: e.target.value })}
                  />
                </div>
                <div className="field">
                  <label>Type</label>
                  <select
                    className="select"
                    value={taskForm.taskType}
                    onChange={(e) => setTaskForm({ ...taskForm, taskType: e.target.value as TaskType })}
                  >
                    <option value="ASSIGNMENT">Assignment</option>
                    <option value="PROJECT">Project</option>
                    <option value="EXAM">Exam</option>
                  </select>
                </div>
                <div className="field">
                  <label>Due Date &amp; Time</label>
                  <input
                    type="datetime-local"
                    className="input"
                    required
                    value={taskForm.dueDate}
                    onChange={(e) => setTaskForm({ ...taskForm, dueDate: e.target.value })}
                  />
                </div>
                <div className="field">
                  <label>Max Score</label>
                  <input
                    type="number"
                    min={1}
                    className="input"
                    required
                    value={taskForm.maxScore}
                    onChange={(e) => setTaskForm({ ...taskForm, maxScore: Number(e.target.value) })}
                  />
                </div>
              </div>
              <div className="field">
                <label>Instructions / Description</label>
                <textarea
                  className="textarea"
                  required
                  value={taskForm.description}
                  onChange={(e) => setTaskForm({ ...taskForm, description: e.target.value })}
                />
              </div>
              <div>
                <button type="submit" className="btn btn-primary">
                  <Plus size={16} />
                  Assign Task
                </button>
              </div>
            </form>
          </div>

          <div className="card">
            <div className="card-header">
              <h3 className="card-title">Tasks &amp; Submissions ({tasks.length})</h3>
            </div>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Title</th>
                    <th>Batch</th>
                    <th>Type</th>
                    <th>Due Date</th>
                    <th>Submissions</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {tasks.map((t) => (
                    <tr key={t.id}>
                      <td>
                        <strong>{t.title}</strong>
                        <div className="muted">{t.description.slice(0, 75)}{t.description.length > 75 ? '...' : ''}</div>
                      </td>
                      <td>{t.batchName}</td>
                      <td><StatusBadge value={t.taskType} /></td>
                      <td className="mono">{t.dueDate.replace('T', ' ').slice(0, 16)}</td>
                      <td>{t.submissionCount}</td>
                      <td>
                        <div className="row-actions">
                          <button
                            type="button"
                            className="btn btn-primary btn-sm"
                            onClick={() => void openGradingModal(t)}
                          >
                            Review &amp; Grade
                          </button>
                          <button
                            type="button"
                            className="btn btn-danger btn-sm"
                            onClick={() => void handleDeleteTask(t.id)}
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

      {gradingTask && (
        <div className="modal-backdrop" onClick={() => setGradingTask(null)}>
          <div className="modal" onClick={(e) => e.stopPropagation()}>
            <div className="card-header">
              <div>
                <h3 className="card-title">Grade Submissions — {gradingTask.title}</h3>
                <div className="muted">Max Score: {gradingTask.maxScore}</div>
              </div>
              <button type="button" className="btn btn-secondary btn-sm" onClick={() => setGradingTask(null)}>
                Close
              </button>
            </div>

            {submissions.length === 0 ? (
              <p className="muted">No student submissions yet.</p>
            ) : (
              <div style={{ display: 'grid', gap: '1rem' }}>
                {submissions.map((sub) => {
                  const g = gradeInputs[sub.id] ?? { score: '', feedback: '' };
                  return (
                    <div
                      key={sub.id}
                      style={{
                        border: '1px solid var(--border)',
                        borderRadius: 10,
                        padding: '1rem',
                        display: 'grid',
                        gap: '0.65rem',
                      }}
                    >
                      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                        <strong>
                          {sub.studentName} <span className="mono muted">{sub.enrollmentNumber ?? ''}</span>
                        </strong>
                        <StatusBadge value={sub.status} />
                      </div>
                      <div style={{ fontSize: '0.9rem', background: 'var(--surface-alt)', padding: '0.65rem', borderRadius: 8 }}>
                        {sub.submissionText}
                        {sub.attachmentUrl && (
                          <div style={{ marginTop: '0.4rem' }}>
                            <a href={sub.attachmentUrl} target="_blank" rel="noreferrer">
                              {sub.attachmentUrl}
                            </a>
                          </div>
                        )}
                      </div>
                      <div className="form-grid">
                        <div className="field">
                          <label>Score (0–{gradingTask.maxScore})</label>
                          <input
                            type="number"
                            min={0}
                            max={gradingTask.maxScore}
                            className="input"
                            value={g.score}
                            onChange={(e) =>
                              setGradeInputs((prev) => ({
                                ...prev,
                                [sub.id]: { ...g, score: e.target.value },
                              }))
                            }
                          />
                        </div>
                        <div className="field">
                          <label>Feedback</label>
                          <input
                            className="input"
                            placeholder="Write constructive feedback..."
                            value={g.feedback}
                            onChange={(e) =>
                              setGradeInputs((prev) => ({
                                ...prev,
                                [sub.id]: { ...g, feedback: e.target.value },
                              }))
                            }
                          />
                        </div>
                      </div>
                      <div>
                        <button
                          type="button"
                          className="btn btn-primary btn-sm"
                          onClick={() => void handleGrade(sub.id)}
                        >
                          Save Grade
                        </button>
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        </div>
      )}
    </Layout>
  );
}
