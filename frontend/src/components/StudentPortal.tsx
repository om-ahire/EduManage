import React, { useEffect, useState } from 'react';
import { CalendarCheck, ClipboardList, LayoutDashboard, Layers, Send } from 'lucide-react';
import { studentApi } from '../api/client';
import type {
  BatchResponse,
  StudentDashboardResponse,
  StudentTaskViewResponse,
} from '../types/api';
import { AttendanceReportPanel } from './AttendanceReportPanel';
import { Layout, type NavItem } from './Layout';
import { StatusBadge } from './StatusBadge';

const NAV_ITEMS: NavItem[] = [
  { id: 'dashboard', label: 'Dashboard', icon: <LayoutDashboard size={18} /> },
  { id: 'batches', label: 'My Batches', icon: <Layers size={18} /> },
  { id: 'attendance', label: 'My Attendance', icon: <CalendarCheck size={18} /> },
  { id: 'tasks', label: 'Tasks & Feedback', icon: <ClipboardList size={18} /> },
];

export function StudentPortal() {
  const [tab, setTab] = useState('dashboard');
  const [dashboard, setDashboard] = useState<StudentDashboardResponse | null>(null);
  const [batches, setBatches] = useState<BatchResponse[]>([]);
  const [tasks, setTasks] = useState<StudentTaskViewResponse[]>([]);
  const [activeTask, setActiveTask] = useState<StudentTaskViewResponse | null>(null);
  const [submissionText, setSubmissionText] = useState('');
  const [attachmentUrl, setAttachmentUrl] = useState('');
  const [banner, setBanner] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  const loadAll = async () => {
    try {
      const [d, b, t] = await Promise.all([
        studentApi.dashboard(),
        studentApi.listBatches(),
        studentApi.listTasks(),
      ]);
      setDashboard(d);
      setBatches(b);
      setTasks(t);
    } catch (err) {
      setBanner({ type: 'error', text: err instanceof Error ? err.message : 'Failed to load student data' });
    }
  };

  useEffect(() => {
    void loadAll();
  }, []);

  const openSubmitModal = (item: StudentTaskViewResponse) => {
    setActiveTask(item);
    setSubmissionText(item.mySubmission?.submissionText ?? '');
    setAttachmentUrl(item.mySubmission?.attachmentUrl ?? '');
  };

  const handleSubmitTask = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!activeTask) return;
    try {
      await studentApi.submitTask(activeTask.task.id, {
        submissionText,
        attachmentUrl: attachmentUrl || undefined,
      });
      setActiveTask(null);
      setBanner({ type: 'success', text: 'Task submitted successfully' });
      await loadAll();
    } catch (err) {
      setBanner({ type: 'error', text: err instanceof Error ? err.message : 'Submission failed' });
    }
  };

  return (
    <Layout title="Student Portal" navItems={NAV_ITEMS} activeTab={tab} onTabChange={setTab}>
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
                <div className="kpi-label">Enrolled Batches</div>
                <div className="kpi-value">{dashboard.enrolledBatchesCount}</div>
                <div className="kpi-sub">Active courses</div>
              </div>
              <div className="kpi-icon"><Layers size={20} /></div>
            </div>
            <div className="kpi-card">
              <div>
                <div className="kpi-label">Attendance Rate</div>
                <div className="kpi-value">{dashboard.attendancePercentage}%</div>
                <div className="kpi-sub">Across enrolled batches</div>
              </div>
              <div className="kpi-icon"><CalendarCheck size={20} /></div>
            </div>
            <div className="kpi-card">
              <div>
                <div className="kpi-label">Pending Tasks</div>
                <div className="kpi-value">{dashboard.pendingTasksCount}</div>
                <div className="kpi-sub">
                  {dashboard.submittedTasksCount} submitted • {dashboard.gradedTasksCount} graded
                </div>
              </div>
              <div className="kpi-icon"><ClipboardList size={20} /></div>
            </div>
          </div>

          <div className="card">
            <div className="card-header">
              <h3 className="card-title">My Enrolled Batches</h3>
              <button type="button" className="btn btn-primary btn-sm" onClick={() => setTab('tasks')}>
                Go to Tasks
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
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  {dashboard.enrolledBatches.map((b) => (
                    <tr key={b.id}>
                      <td><strong>{b.name}</strong></td>
                      <td>{b.courseCode} — {b.courseTitle}</td>
                      <td>{b.trainerName}</td>
                      <td className="muted">{b.scheduleDays} • {b.startTime.slice(0, 5)}–{b.endTime.slice(0, 5)}</td>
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
            <h3 className="card-title">Enrolled Batches ({batches.length})</h3>
          </div>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Batch</th>
                  <th>Course</th>
                  <th>Trainer</th>
                  <th>Trainer Email</th>
                  <th>Schedule</th>
                  <th>Dates</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {batches.map((b) => (
                  <tr key={b.id}>
                    <td><strong>{b.name}</strong></td>
                    <td>{b.courseCode} — {b.courseTitle}</td>
                    <td>{b.trainerName}</td>
                    <td className="muted">{b.trainerEmail}</td>
                    <td className="muted">{b.scheduleDays} ({b.startTime.slice(0, 5)}–{b.endTime.slice(0, 5)})</td>
                    <td className="mono">{b.startDate} → {b.endDate}</td>
                    <td><StatusBadge value={b.status} /></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {tab === 'attendance' && (
        <AttendanceReportPanel
          title="My Attendance History"
          batches={batches}
          fetchReport={studentApi.attendanceReport}
          hideStudentSummaries
        />
      )}

      {tab === 'tasks' && (
        <div className="card">
          <div className="card-header">
            <h3 className="card-title">Assigned Tasks &amp; Grades ({tasks.length})</h3>
          </div>
          {tasks.length === 0 ? (
            <p className="muted">No tasks have been assigned to your batches yet.</p>
          ) : (
            <div style={{ display: 'grid', gap: '1rem' }}>
              {tasks.map((item) => {
                const { task, mySubmission } = item;
                const status = mySubmission ? mySubmission.status : 'PENDING';
                return (
                  <div
                    key={task.id}
                    style={{
                      border: '1px solid var(--border)',
                      borderRadius: 12,
                      padding: '1.1rem',
                      display: 'grid',
                      gap: '0.65rem',
                    }}
                  >
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: '1rem', flexWrap: 'wrap' }}>
                      <div>
                        <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', flexWrap: 'wrap' }}>
                          <strong style={{ fontSize: '1.02rem' }}>{task.title}</strong>
                          <StatusBadge value={task.taskType} />
                          <StatusBadge value={status} />
                        </div>
                        <div className="muted" style={{ marginTop: '0.2rem' }}>
                          {task.batchName} • Due {task.dueDate.replace('T', ' ').slice(0, 16)} • Max Score: {task.maxScore}
                        </div>
                      </div>
                      {status !== 'GRADED' && (
                        <button
                          type="button"
                          className="btn btn-primary btn-sm"
                          onClick={() => openSubmitModal(item)}
                        >
                          <Send size={14} />
                          {mySubmission ? 'Update Submission' : 'Submit Task'}
                        </button>
                      )}
                    </div>

                    <p style={{ margin: 0, fontSize: '0.92rem', color: '#334155' }}>{task.description}</p>

                    {mySubmission && (
                      <div
                        style={{
                          background: 'var(--surface-alt)',
                          border: '1px solid var(--border)',
                          borderRadius: 8,
                          padding: '0.75rem',
                          fontSize: '0.88rem',
                        }}
                      >
                        <div>
                          <strong>Your Submission:</strong> {mySubmission.submissionText}
                        </div>
                        {mySubmission.status === 'GRADED' && (
                          <div style={{ marginTop: '0.45rem', color: 'var(--success)' }}>
                            <strong>
                              Grade: {mySubmission.score} / {task.maxScore}
                            </strong>
                            {mySubmission.feedback && (
                              <span style={{ color: 'var(--text)' }}> — Feedback: {mySubmission.feedback}</span>
                            )}
                          </div>
                        )}
                      </div>
                    )}
                  </div>
                );
              })}
            </div>
          )}
        </div>
      )}

      {activeTask && (
        <div className="modal-backdrop" onClick={() => setActiveTask(null)}>
          <div className="modal" onClick={(e) => e.stopPropagation()}>
            <div className="card-header">
              <h3 className="card-title">Submit — {activeTask.task.title}</h3>
              <button type="button" className="btn btn-secondary btn-sm" onClick={() => setActiveTask(null)}>
                Cancel
              </button>
            </div>
            <form onSubmit={handleSubmitTask} style={{ display: 'grid', gap: '0.9rem' }}>
              <div className="field">
                <label>Solution / Notes</label>
                <textarea
                  className="textarea"
                  required
                  placeholder="Describe your solution, repository summary, or exam answer..."
                  value={submissionText}
                  onChange={(e) => setSubmissionText(e.target.value)}
                />
              </div>
              <div className="field">
                <label>Attachment / Repository URL (optional)</label>
                <input
                  className="input"
                  placeholder="https://github.com/..."
                  value={attachmentUrl}
                  onChange={(e) => setAttachmentUrl(e.target.value)}
                />
              </div>
              <button type="submit" className="btn btn-primary">
                <Send size={16} />
                Submit Work
              </button>
            </form>
          </div>
        </div>
      )}
    </Layout>
  );
}
