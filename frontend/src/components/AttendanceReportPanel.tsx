import { useEffect, useState } from 'react';
import type { AttendanceReportResponse, BatchResponse, ReportPeriod } from '../types/api';
import { StatusBadge } from './StatusBadge';

interface AttendanceReportPanelProps {
  title: string;
  batches: BatchResponse[];
  fetchReport: (params: {
    batchId?: number;
    period?: ReportPeriod;
    referenceDate?: string;
    startDate?: string;
    endDate?: string;
  }) => Promise<AttendanceReportResponse>;
  hideStudentSummaries?: boolean;
}

export function AttendanceReportPanel({
  title,
  batches,
  fetchReport,
  hideStudentSummaries = false,
}: AttendanceReportPanelProps) {
  const [batchId, setBatchId] = useState<string>('');
  const [period, setPeriod] = useState<string>('MONTHLY');
  const [referenceDate, setReferenceDate] = useState<string>(() => new Date().toISOString().slice(0, 10));
  const [startDate, setStartDate] = useState<string>('');
  const [endDate, setEndDate] = useState<string>('');
  const [report, setReport] = useState<AttendanceReportResponse | null>(null);
  const [loading, setLoading] = useState<boolean>(false);
  const [error, setError] = useState<string | null>(null);

  const load = async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await fetchReport({
        batchId: batchId ? Number(batchId) : undefined,
        period: period ? (period as ReportPeriod) : undefined,
        referenceDate: period && period !== 'CUSTOM' ? referenceDate : undefined,
        startDate: period === 'CUSTOM' && startDate ? startDate : undefined,
        endDate: period === 'CUSTOM' && endDate ? endDate : undefined,
      });
      setReport(data);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load attendance report');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load();
  }, [batchId, period, referenceDate]);

  return (
    <div className="card">
      <div className="card-header">
        <h3 className="card-title">{title}</h3>
        <button type="button" className="btn btn-secondary btn-sm" onClick={() => void load()} disabled={loading}>
          {loading ? 'Loading...' : 'Refresh Report'}
        </button>
      </div>

      <div className="form-grid" style={{ marginBottom: '1.1rem' }}>
        <div className="field">
          <label>Batch</label>
          <select className="select" value={batchId} onChange={(e) => setBatchId(e.target.value)}>
            <option value="">All Batches</option>
            {batches.map((b) => (
              <option key={b.id} value={b.id}>
                {b.name} ({b.courseCode})
              </option>
            ))}
          </select>
        </div>

        <div className="field">
          <label>Tracking Period</label>
          <select className="select" value={period} onChange={(e) => setPeriod(e.target.value)}>
            <option value="">All Time</option>
            <option value="SESSION">Single Session</option>
            <option value="WEEKLY">Weekly</option>
            <option value="MONTHLY">Monthly</option>
            <option value="CUSTOM">Custom Range</option>
          </select>
        </div>

        {period && period !== 'CUSTOM' && (
          <div className="field">
            <label>Reference Date</label>
            <input
              type="date"
              className="input"
              value={referenceDate}
              onChange={(e) => setReferenceDate(e.target.value)}
            />
          </div>
        )}

        {period === 'CUSTOM' && (
          <>
            <div className="field">
              <label>Start Date</label>
              <input type="date" className="input" value={startDate} onChange={(e) => setStartDate(e.target.value)} />
            </div>
            <div className="field">
              <label>End Date</label>
              <input type="date" className="input" value={endDate} onChange={(e) => setEndDate(e.target.value)} />
            </div>
            <div className="field" style={{ justifyContent: 'flex-end' }}>
              <button type="button" className="btn btn-primary" onClick={() => void load()}>
                Apply Range
              </button>
            </div>
          </>
        )}
      </div>

      {error && <div className="alert alert-error" style={{ marginBottom: '1rem' }}>{error}</div>}

      {report && (
        <div style={{ display: 'grid', gap: '1.25rem' }}>
          <div className="kpi-grid">
            <div className="kpi-card">
              <div>
                <div className="kpi-label">Attendance Rate</div>
                <div className="kpi-value">{report.overallAttendancePercentage}%</div>
                <div className="kpi-sub">{report.totalRecords} total records</div>
              </div>
            </div>
            <div className="kpi-card">
              <div>
                <div className="kpi-label">Present / Late</div>
                <div className="kpi-value">
                  {report.presentCount} / {report.lateCount}
                </div>
                <div className="kpi-sub">Counted as attended</div>
              </div>
            </div>
            <div className="kpi-card">
              <div>
                <div className="kpi-label">Absent / Excused</div>
                <div className="kpi-value">
                  {report.absentCount} / {report.excusedCount}
                </div>
                <div className="kpi-sub">
                  {report.startDate && report.endDate ? `${report.startDate} to ${report.endDate}` : 'All dates'}
                </div>
              </div>
            </div>
          </div>

          {!hideStudentSummaries && report.studentSummaries.length > 0 && (
            <div>
              <h4 style={{ margin: '0 0 0.6rem', fontSize: '0.94rem' }}>Student Breakdown</h4>
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Student</th>
                      <th>Enrollment #</th>
                      <th>Present</th>
                      <th>Late</th>
                      <th>Absent</th>
                      <th>Excused</th>
                      <th>Rate</th>
                    </tr>
                  </thead>
                  <tbody>
                    {report.studentSummaries.map((s) => (
                      <tr key={s.studentId}>
                        <td><strong>{s.studentName}</strong></td>
                        <td className="mono">{s.enrollmentNumber ?? '—'}</td>
                        <td>{s.presentCount}</td>
                        <td>{s.lateCount}</td>
                        <td>{s.absentCount}</td>
                        <td>{s.excusedCount}</td>
                        <td><strong>{s.attendancePercentage}%</strong></td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}

          <div>
            <h4 style={{ margin: '0 0 0.6rem', fontSize: '0.94rem' }}>Session Log</h4>
            {report.records.length === 0 ? (
              <p className="muted">No attendance records match the selected filters.</p>
            ) : (
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Date</th>
                      <th>Batch</th>
                      <th>Student</th>
                      <th>Status</th>
                      <th>Remarks</th>
                      <th>Marked By</th>
                    </tr>
                  </thead>
                  <tbody>
                    {report.records.map((rec) => (
                      <tr key={rec.id}>
                        <td className="mono">{rec.sessionDate}</td>
                        <td>{rec.batchName}</td>
                        <td>{rec.studentName}</td>
                        <td><StatusBadge value={rec.status} /></td>
                        <td className="muted">{rec.remarks ?? '—'}</td>
                        <td className="muted">{rec.markedByName}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
