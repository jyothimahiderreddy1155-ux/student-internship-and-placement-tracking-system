import React, { useCallback, useEffect, useState } from 'react';
import {
  CalendarClock,
  Plus,
  Wand2,
  Video,
  MapPin,
  RefreshCw,
  XCircle,
  MessageSquarePlus,
  Clock,
  CheckCircle2,
} from 'lucide-react';
import { apiClient, getApiErrorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import {
  ApplicationResponse,
  InterviewMode,
  InterviewResponse,
  OpportunityResponse,
  UserSummary,
} from '../types';
import { StatusBadge } from '../components/StatusBadge';
import { EmptyState } from '../components/EmptyState';
import { LoadingCards } from '../components/Skeleton';

interface AvailabilityBlock {
  id: number;
  startTime: string;
  endTime: string;
  availabilityType: string;
  reason?: string;
}

interface UnscheduledReport {
  applicationId: number;
  studentName: string;
  rollNumber: string;
  reason: string;
}

export const InterviewsPage: React.FC = () => {
  const { user } = useAuth();
  const { showToast } = useToast();

  const [interviews, setInterviews] = useState<InterviewResponse[]>([]);
  const [opportunities, setOpportunities] = useState<OpportunityResponse[]>([]);
  const [applications, setApplications] = useState<ApplicationResponse[]>([]);
  const [interviewers, setInterviewers] = useState<UserSummary[]>([]);
  const [availability, setAvailability] = useState<AvailabilityBlock[]>([]);
  const [loading, setLoading] = useState(true);

  const [viewMode, setViewMode] = useState<'AGENDA' | 'CALENDAR'>('AGENDA');
  const [modeFilter, setModeFilter] = useState('ALL');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [dateFilter, setDateFilter] = useState('');

  const [showSchedule, setShowSchedule] = useState(false);
  const [schedOppId, setSchedOppId] = useState<number | ''>('');
  const [schedTitle, setSchedTitle] = useState('');
  const [schedMode, setSchedMode] = useState<InterviewMode>('ONLINE');
  const [schedStart, setSchedStart] = useState('');
  const [schedEnd, setSchedEnd] = useState('');
  const [meetingUrl, setMeetingUrl] = useState('https://meet.google.com/demo-interview');
  const [platformName, setPlatformName] = useState('Google Meet');
  const [venue, setVenue] = useState('Placement Cell');
  const [building, setBuilding] = useState('Academic Block C');
  const [roomNumber, setRoomNumber] = useState('CR-201');
  const [selectedAppIds, setSelectedAppIds] = useState<number[]>([]);
  const [selectedInterviewerIds, setSelectedInterviewerIds] = useState<number[]>([]);

  const [showAuto, setShowAuto] = useState(false);
  const [autoDuration, setAutoDuration] = useState(45);
  const [autoBuffer, setAutoBuffer] = useState(15);
  const [autoReport, setAutoReport] = useState<{ scheduledCount: number; unscheduled: UnscheduledReport[] } | null>(null);

  const [rescheduleTarget, setRescheduleTarget] = useState<InterviewResponse | null>(null);
  const [reschedStart, setReschedStart] = useState('');
  const [reschedEnd, setReschedEnd] = useState('');
  const [reschedReason, setReschedReason] = useState('');

  const [cancelTarget, setCancelTarget] = useState<InterviewResponse | null>(null);
  const [cancelReason, setCancelReason] = useState('');

  const [feedbackTarget, setFeedbackTarget] = useState<InterviewResponse | null>(null);
  const [fbAppId, setFbAppId] = useState<number | ''>('');
  const [fbTech, setFbTech] = useState(4);
  const [fbComm, setFbComm] = useState(4);
  const [fbProb, setFbProb] = useState(4);
  const [fbOverall, setFbOverall] = useState(4);
  const [fbRec, setFbRec] = useState('ADVANCE');
  const [fbComments, setFbComments] = useState('');

  const [showAvailability, setShowAvailability] = useState(false);
  const [availStart, setAvailStart] = useState('');
  const [availEnd, setAvailEnd] = useState('');
  const [availReason, setAvailReason] = useState('');

  const canManage = user?.role === 'PLACEMENT_OFFICER' || user?.role === 'ADMIN' || user?.role === 'RECRUITER';

  const loadData = useCallback(async () => {
    setLoading(true);
    try {
      const intRes = await apiClient.get<InterviewResponse[]>('/interviews');
      setInterviews(intRes.data);
      if (canManage) {
        const [oppRes, appRes, ivRes, avRes] = await Promise.all([
          apiClient.get<OpportunityResponse[]>('/opportunities'),
          apiClient.get<ApplicationResponse[]>('/applications'),
          apiClient.get<UserSummary[]>('/interviews/interviewers'),
          apiClient.get<AvailabilityBlock[]>('/interviews/availability/me'),
        ]);
        setOpportunities(oppRes.data);
        setApplications(appRes.data);
        setInterviewers(ivRes.data);
        setAvailability(avRes.data);
        if (oppRes.data.length && !schedOppId) setSchedOppId(oppRes.data[0].id);
        if (ivRes.data.length && selectedInterviewerIds.length === 0) setSelectedInterviewerIds([ivRes.data[0].id]);
      }
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    } finally {
      setLoading(false);
    }
  }, [canManage, schedOppId, selectedInterviewerIds.length, showToast]);

  useEffect(() => {
    void loadData();
  }, [loadData]);

  const oppApplications = applications.filter(
    (a) => a.opportunityId === Number(schedOppId) && !['REJECTED', 'WITHDRAWN'].includes(a.status)
  );

  const toggleId = (setList: React.Dispatch<React.SetStateAction<number[]>>, id: number) => {
    setList((prev) => (prev.includes(id) ? prev.filter((x) => x !== id) : [...prev, id]));
  };

  const handleSchedule = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await apiClient.post('/interviews', {
        opportunityId: Number(schedOppId),
        title: schedTitle,
        mode: schedMode,
        startTime: `${schedStart}:00`,
        endTime: `${schedEnd}:00`,
        meetingUrl: schedMode !== 'OFFLINE' ? meetingUrl : null,
        platformName: schedMode !== 'OFFLINE' ? platformName : null,
        venue: schedMode !== 'ONLINE' ? venue : null,
        building: schedMode !== 'ONLINE' ? building : null,
        roomNumber: schedMode !== 'ONLINE' ? roomNumber : null,
        applicationIds: selectedAppIds,
        interviewerUserIds: selectedInterviewerIds,
      });
      showToast('Interview booked!', 'success');
      setShowSchedule(false);
      setSelectedAppIds([]);
      await loadData();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const handleAutoSchedule = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      const res = await apiClient.post<{ scheduled: InterviewResponse[]; unscheduled: UnscheduledReport[] }>(
        '/interviews/auto-schedule',
        {
          opportunityId: Number(schedOppId),
          titlePrefix: schedTitle || undefined,
          mode: schedMode,
          windowStart: `${schedStart}:00`,
          windowEnd: `${schedEnd}:00`,
          durationMinutes: Number(autoDuration),
          bufferMinutes: Number(autoBuffer),
          meetingUrl: schedMode !== 'OFFLINE' ? meetingUrl : null,
          platformName: schedMode !== 'OFFLINE' ? platformName : null,
          venue: schedMode !== 'ONLINE' ? venue : null,
          building: schedMode !== 'ONLINE' ? building : null,
          roomNumber: schedMode !== 'ONLINE' ? roomNumber : null,
          applicationIds: selectedAppIds,
          interviewerUserIds: selectedInterviewerIds,
        }
      );
      setAutoReport({ scheduledCount: res.data.scheduled.length, unscheduled: res.data.unscheduled });
      showToast(`Booked ${res.data.scheduled.length} interview(s)`, 'success');
      await loadData();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const handleReschedule = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!rescheduleTarget) return;
    try {
      await apiClient.patch(`/interviews/${rescheduleTarget.id}/reschedule`, {
        startTime: `${reschedStart}:00`,
        endTime: `${reschedEnd}:00`,
        reason: reschedReason,
      });
      showToast('Interview time changed', 'success');
      setRescheduleTarget(null);
      await loadData();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const handleCancel = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!cancelTarget) return;
    try {
      await apiClient.patch(`/interviews/${cancelTarget.id}/cancel`, { reason: cancelReason });
      showToast('Interview cancelled', 'success');
      setCancelTarget(null);
      setCancelReason('');
      await loadData();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const handleComplete = async (id: number) => {
    try {
      await apiClient.patch(`/interviews/${id}/complete`);
      showToast('Interview marked finished', 'success');
      await loadData();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const handleFeedback = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!feedbackTarget || !fbAppId) return;
    try {
      await apiClient.post(`/interviews/${feedbackTarget.id}/feedback`, {
        applicationId: Number(fbAppId),
        technicalScore: fbTech,
        communicationScore: fbComm,
        problemSolvingScore: fbProb,
        overallRating: fbOverall,
        recommendation: fbRec,
        comments: fbComments,
      });
      showToast('Review saved', 'success');
      setFeedbackTarget(null);
      setFbComments('');
      await loadData();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const handleAddAvailability = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await apiClient.post('/interviews/availability', {
        startTime: `${availStart}:00`,
        endTime: `${availEnd}:00`,
        availabilityType: 'UNAVAILABLE',
        reason: availReason,
      });
      showToast('Busy time saved', 'success');
      setAvailReason('');
      await loadData();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const handleDeleteAvailability = async (id: number) => {
    try {
      await apiClient.delete(`/interviews/availability/${id}`);
      await loadData();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const filtered = interviews.filter((iv) => {
    if (modeFilter !== 'ALL' && iv.mode !== modeFilter) return false;
    if (statusFilter !== 'ALL' && iv.status !== statusFilter) return false;
    if (dateFilter && !iv.startTime.startsWith(dateFilter)) return false;
    return true;
  });

  const groupedByDate = filtered.reduce<Record<string, InterviewResponse[]>>((acc, item) => {
    const day = item.startTime.slice(0, 10);
    acc[day] = acc[day] || [];
    acc[day].push(item);
    return acc;
  }, {});

  if (loading) return <LoadingCards count={3} />;

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Interviews &amp; Schedule</h1>
          <p className="text-sm text-slate-500">
            {user?.role === 'STUDENT'
              ? 'Check your interview date, time, and meeting link or room.'
              : 'Book interviews automatically without any overlapping time slots.'}
          </p>
        </div>
        {canManage && (
          <div className="flex flex-wrap gap-2">
            <button
              onClick={() => setShowAvailability(true)}
              className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl border border-slate-300 bg-white text-xs font-semibold hover:bg-slate-50"
            >
              <Clock className="w-4 h-4" />
              Mark Busy Times
            </button>
            <button
              onClick={() => {
                setAutoReport(null);
                setShowAuto(true);
              }}
              className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl bg-slate-900 text-white text-xs font-semibold hover:bg-slate-800"
            >
              <Wand2 className="w-4 h-4" />
              Auto-Schedule Many
            </button>
            <button
              onClick={() => setShowSchedule(true)}
              className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl bg-indigo-600 text-white text-xs font-semibold hover:bg-indigo-700"
            >
              <Plus className="w-4 h-4" />
              Book Interview
            </button>
          </div>
        )}
      </div>

      {/* Filters */}
      <div className="flex flex-wrap items-center gap-3 bg-white p-4 rounded-2xl border border-slate-200">
        <div className="inline-flex rounded-xl bg-slate-100 p-1">
          {(['AGENDA', 'CALENDAR'] as const).map((vm) => (
            <button
              key={vm}
              onClick={() => setViewMode(vm)}
              className={`px-3 py-1.5 rounded-lg text-xs font-semibold ${
                viewMode === vm ? 'bg-white text-indigo-600 shadow-sm' : 'text-slate-600'
              }`}
            >
              {vm === 'AGENDA' ? 'List View' : 'Day-by-Day Calendar'}
            </button>
          ))}
        </div>
        <input
          type="date"
          value={dateFilter}
          onChange={(e) => setDateFilter(e.target.value)}
          className="px-3 py-1.5 rounded-xl border border-slate-300 text-xs"
        />
        <select value={modeFilter} onChange={(e) => setModeFilter(e.target.value)} className="px-3 py-1.5 rounded-xl border border-slate-300 text-xs bg-white">
          <option value="ALL">Online &amp; In-Person</option>
          <option value="ONLINE">Online Only</option>
          <option value="OFFLINE">In-Person Only</option>
          <option value="HYBRID">Hybrid</option>
        </select>
        <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)} className="px-3 py-1.5 rounded-xl border border-slate-300 text-xs bg-white">
          <option value="ALL">All Statuses</option>
          <option value="SCHEDULED">Scheduled</option>
          <option value="RESCHEDULED">Time Changed</option>
          <option value="COMPLETED">Finished</option>
          <option value="CANCELLED">Cancelled</option>
        </select>
        {dateFilter && (
          <button onClick={() => setDateFilter('')} className="text-xs text-indigo-600 font-semibold">
            Show all dates
          </button>
        )}
      </div>

      {filtered.length === 0 ? (
        <EmptyState title="No interviews scheduled" description="No interview timings match your filter." />
      ) : viewMode === 'CALENDAR' ? (
        <div className="space-y-5">
          {Object.entries(groupedByDate).map(([day, items]) => (
            <div key={day} className="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm">
              <h3 className="text-sm font-bold text-indigo-700 mb-3 flex items-center gap-2">
                <CalendarClock className="w-4 h-4" />
                {new Date(`${day}T00:00:00`).toDateString()} ({items.length})
              </h3>
              <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                {items.map((iv) => (
                  <div key={iv.id} className="p-4 rounded-xl border border-slate-200 bg-slate-50/70">
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-xs font-bold text-slate-900">
                        {iv.startTime.slice(11, 16)} – {iv.endTime.slice(11, 16)}
                      </span>
                      <StatusBadge status={iv.status} />
                    </div>
                    <div className="font-semibold text-sm text-slate-900 mt-1">{iv.title}</div>
                    <div className="text-xs text-slate-500 mt-0.5">{iv.companyName} • {iv.mode}</div>
                  </div>
                ))}
              </div>
            </div>
          ))}
        </div>
      ) : (
        <div className="space-y-4">
          {filtered.map((iv) => {
            const candidates = iv.participants.filter((p) => p.participantRole === 'CANDIDATE');
            const panel = iv.participants.filter((p) => p.participantRole === 'INTERVIEWER');
            return (
              <div key={iv.id} className="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm">
                <div className="flex flex-col md:flex-row md:items-start md:justify-between gap-3">
                  <div>
                    <div className="flex items-center gap-2 flex-wrap">
                      <span className="text-xs font-bold text-indigo-600 uppercase">{iv.companyName}</span>
                      <StatusBadge status={iv.status} />
                      <StatusBadge status={iv.mode} />
                      {iv.rescheduleCount > 0 && (
                        <span className="text-[11px] text-amber-700 font-semibold">
                          Changed {iv.rescheduleCount}x
                        </span>
                      )}
                    </div>
                    <h3 className="text-lg font-bold text-slate-900 mt-1">{iv.title}</h3>
                    <p className="text-xs text-slate-500 mt-0.5">
                      {new Date(iv.startTime).toLocaleString()} to {new Date(iv.endTime).toLocaleTimeString()}
                      {iv.roundName ? ` • ${iv.roundName}` : ''}
                    </p>
                  </div>

                  {canManage && iv.status !== 'CANCELLED' && (
                    <div className="flex flex-wrap gap-2">
                      {iv.status !== 'COMPLETED' && (
                        <>
                          <button
                            onClick={() => {
                              setRescheduleTarget(iv);
                              setReschedStart(iv.startTime.slice(0, 16));
                              setReschedEnd(iv.endTime.slice(0, 16));
                            }}
                            className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg border border-slate-300 text-xs font-semibold hover:bg-slate-50"
                          >
                            <RefreshCw className="w-3.5 h-3.5" />
                            Change Time
                          </button>
                          <button
                            onClick={() => handleComplete(iv.id)}
                            className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg bg-emerald-50 text-emerald-700 text-xs font-semibold hover:bg-emerald-100"
                          >
                            <CheckCircle2 className="w-3.5 h-3.5" />
                            Done
                          </button>
                          <button
                            onClick={() => setCancelTarget(iv)}
                            className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg bg-rose-50 text-rose-700 text-xs font-semibold hover:bg-rose-100"
                          >
                            <XCircle className="w-3.5 h-3.5" />
                            Cancel
                          </button>
                        </>
                      )}
                      {candidates.length > 0 && (
                        <button
                          onClick={() => {
                            setFeedbackTarget(iv);
                            setFbAppId(candidates[0].applicationId || '');
                          }}
                          className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg bg-indigo-50 text-indigo-700 text-xs font-semibold hover:bg-indigo-100"
                        >
                          <MessageSquarePlus className="w-3.5 h-3.5" />
                          Add Review ({iv.feedback.length})
                        </button>
                      )}
                    </div>
                  )}
                </div>

                <div className="mt-4 grid grid-cols-1 md:grid-cols-3 gap-3 text-xs bg-slate-50 rounded-xl p-3.5">
                  <div>
                    <span className="font-semibold text-slate-700">Where to Join:</span>
                    {iv.meetingUrl && (
                      <div className="mt-1 flex items-center gap-1 text-indigo-600 truncate">
                        <Video className="w-3.5 h-3.5 shrink-0" />
                        <a href={iv.meetingUrl} target="_blank" rel="noreferrer" className="underline truncate">
                          {iv.platformName || 'Open Video Link'}
                        </a>
                      </div>
                    )}
                    {iv.venue && (
                      <div className="mt-1 flex items-center gap-1 text-slate-600">
                        <MapPin className="w-3.5 h-3.5 shrink-0" />
                        {iv.venue}, {iv.building} ({iv.roomNumber})
                      </div>
                    )}
                  </div>
                  <div>
                    <span className="font-semibold text-slate-700">Students ({candidates.length}):</span>
                    <div className="mt-1 text-slate-600">{candidates.map((c) => c.fullName).join(', ') || '—'}</div>
                  </div>
                  <div>
                    <span className="font-semibold text-slate-700">Interviewers ({panel.length}):</span>
                    <div className="mt-1 text-slate-600">{panel.map((p) => p.fullName).join(', ') || '—'}</div>
                  </div>
                </div>
                {iv.cancellationReason && (
                  <p className="mt-2 text-xs text-rose-700">Why cancelled: {iv.cancellationReason}</p>
                )}
              </div>
            );
          })}
        </div>
      )}

      {/* Book / Auto-Schedule Modal */}
      {(showSchedule || showAuto) && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4">
          <form
            onSubmit={showAuto ? handleAutoSchedule : handleSchedule}
            className="bg-white rounded-2xl max-w-2xl w-full max-h-[90vh] overflow-y-auto p-6 shadow-2xl space-y-4"
          >
            <div className="flex justify-between items-center border-b border-slate-200 pb-3">
              <h3 className="text-lg font-bold text-slate-900">
                {showAuto ? 'Auto-Schedule Interviews' : 'Book an Interview'}
              </h3>
              <button
                type="button"
                onClick={() => {
                  setShowSchedule(false);
                  setShowAuto(false);
                }}
                className="text-xs font-semibold text-slate-500"
              >
                Close
              </button>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-sm">
              <div>
                <label className="block text-xs font-semibold mb-1">Job Role</label>
                <select value={schedOppId} onChange={(e) => { setSchedOppId(Number(e.target.value)); setSelectedAppIds([]); }} className="w-full px-3 py-2 rounded-xl border border-slate-300">
                  {opportunities.map((o) => (
                    <option key={o.id} value={o.id}>{o.title} ({o.companyName})</option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-xs font-semibold mb-1">{showAuto ? 'Name Prefix' : 'Interview Name'}</label>
                <input required={!showAuto} value={schedTitle} onChange={(e) => setSchedTitle(e.target.value)} placeholder="Round 1 Technical" className="w-full px-3 py-2 rounded-xl border border-slate-300" />
              </div>
              <div>
                <label className="block text-xs font-semibold mb-1">{showAuto ? 'Available From' : 'Start Time'}</label>
                <input type="datetime-local" required value={schedStart} onChange={(e) => setSchedStart(e.target.value)} className="w-full px-3 py-2 rounded-xl border border-slate-300" />
              </div>
              <div>
                <label className="block text-xs font-semibold mb-1">{showAuto ? 'Available Until' : 'End Time'}</label>
                <input type="datetime-local" required value={schedEnd} onChange={(e) => setSchedEnd(e.target.value)} className="w-full px-3 py-2 rounded-xl border border-slate-300" />
              </div>
              <div>
                <label className="block text-xs font-semibold mb-1">Format</label>
                <select value={schedMode} onChange={(e) => setSchedMode(e.target.value as InterviewMode)} className="w-full px-3 py-2 rounded-xl border border-slate-300">
                  <option value="ONLINE">Online Video Call</option>
                  <option value="OFFLINE">In-Person (Campus)</option>
                  <option value="HYBRID">Hybrid (Both)</option>
                </select>
              </div>
              {showAuto && (
                <div className="flex gap-2">
                  <div className="flex-1">
                    <label className="block text-xs font-semibold mb-1">Each Slot (mins)</label>
                    <input type="number" min={15} max={240} value={autoDuration} onChange={(e) => setAutoDuration(Number(e.target.value))} className="w-full px-3 py-2 rounded-xl border border-slate-300" />
                  </div>
                  <div className="flex-1">
                    <label className="block text-xs font-semibold mb-1">Break (mins)</label>
                    <input type="number" min={0} max={120} value={autoBuffer} onChange={(e) => setAutoBuffer(Number(e.target.value))} className="w-full px-3 py-2 rounded-xl border border-slate-300" />
                  </div>
                </div>
              )}
            </div>

            {schedMode !== 'OFFLINE' && (
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-sm">
                <div>
                  <label className="block text-xs font-semibold mb-1">Video Call Link</label>
                  <input required value={meetingUrl} onChange={(e) => setMeetingUrl(e.target.value)} className="w-full px-3 py-2 rounded-xl border border-slate-300" />
                </div>
                <div>
                  <label className="block text-xs font-semibold mb-1">App Name</label>
                  <input value={platformName} onChange={(e) => setPlatformName(e.target.value)} className="w-full px-3 py-2 rounded-xl border border-slate-300" />
                </div>
              </div>
            )}

            {schedMode !== 'ONLINE' && (
              <div className="grid grid-cols-3 gap-3 text-sm">
                <div>
                  <label className="block text-xs font-semibold mb-1">Place</label>
                  <input required value={venue} onChange={(e) => setVenue(e.target.value)} className="w-full px-3 py-2 rounded-xl border border-slate-300" />
                </div>
                <div>
                  <label className="block text-xs font-semibold mb-1">Building</label>
                  <input required value={building} onChange={(e) => setBuilding(e.target.value)} className="w-full px-3 py-2 rounded-xl border border-slate-300" />
                </div>
                <div>
                  <label className="block text-xs font-semibold mb-1">Room</label>
                  <input required value={roomNumber} onChange={(e) => setRoomNumber(e.target.value)} className="w-full px-3 py-2 rounded-xl border border-slate-300" />
                </div>
              </div>
            )}

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 text-xs">
              <div className="border border-slate-200 rounded-xl p-3 max-h-40 overflow-y-auto">
                <div className="font-bold text-slate-800 mb-2">Pick Students ({oppApplications.length})</div>
                {oppApplications.length === 0 ? (
                  <p className="text-slate-400">No active student applicants for this job.</p>
                ) : (
                  oppApplications.map((a) => (
                    <label key={a.id} className="flex items-center gap-2 py-1">
                      <input type="checkbox" checked={selectedAppIds.includes(a.id)} onChange={() => toggleId(setSelectedAppIds, a.id)} />
                      <span>{a.studentName} ({a.rollNumber})</span>
                    </label>
                  ))
                )}
              </div>
              <div className="border border-slate-200 rounded-xl p-3 max-h-40 overflow-y-auto">
                <div className="font-bold text-slate-800 mb-2">Pick Interviewers ({interviewers.length})</div>
                {interviewers.map((iv) => (
                  <label key={iv.id} className="flex items-center gap-2 py-1">
                    <input type="checkbox" checked={selectedInterviewerIds.includes(iv.id)} onChange={() => toggleId(setSelectedInterviewerIds, iv.id)} />
                    <span>{iv.fullName}</span>
                  </label>
                ))}
              </div>
            </div>

            {autoReport && (
              <div className="rounded-xl bg-slate-50 border border-slate-200 p-3 text-xs space-y-2">
                <div className="font-bold text-emerald-700">Booked {autoReport.scheduledCount} interview(s).</div>
                {autoReport.unscheduled.length > 0 && (
                  <div className="space-y-1 text-rose-700">
                    <div className="font-semibold">Could Not Book (Time Clash):</div>
                    {autoReport.unscheduled.map((u) => (
                      <div key={u.applicationId}>• {u.studentName} ({u.rollNumber}): {u.reason}</div>
                    ))}
                  </div>
                )}
              </div>
            )}

            <div className="flex justify-end gap-2 pt-2">
              <button type="button" onClick={() => { setShowSchedule(false); setShowAuto(false); }} className="px-4 py-2 rounded-xl bg-slate-100 text-sm">
                Close
              </button>
              <button
                type="submit"
                disabled={selectedAppIds.length === 0 || selectedInterviewerIds.length === 0}
                className="px-5 py-2 rounded-xl bg-indigo-600 text-white text-sm font-semibold disabled:opacity-40"
              >
                {showAuto ? 'Auto-Book Slots' : 'Book Interview'}
              </button>
            </div>
          </form>
        </div>
      )}

      {/* Change Time Modal */}
      {rescheduleTarget && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4">
          <form onSubmit={handleReschedule} className="bg-white rounded-2xl max-w-md w-full p-6 shadow-xl space-y-4">
            <h3 className="text-lg font-bold text-slate-900">Change Interview Time</h3>
            <div className="space-y-3 text-sm">
              <div>
                <label className="block text-xs font-semibold mb-1">New Start Time</label>
                <input type="datetime-local" required value={reschedStart} onChange={(e) => setReschedStart(e.target.value)} className="w-full px-3 py-2 rounded-xl border border-slate-300" />
              </div>
              <div>
                <label className="block text-xs font-semibold mb-1">New End Time</label>
                <input type="datetime-local" required value={reschedEnd} onChange={(e) => setReschedEnd(e.target.value)} className="w-full px-3 py-2 rounded-xl border border-slate-300" />
              </div>
              <div>
                <label className="block text-xs font-semibold mb-1">Reason for Change</label>
                <input value={reschedReason} onChange={(e) => setReschedReason(e.target.value)} className="w-full px-3 py-2 rounded-xl border border-slate-300" />
              </div>
            </div>
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setRescheduleTarget(null)} className="px-4 py-2 rounded-xl bg-slate-100 text-sm">Back</button>
              <button type="submit" className="px-4 py-2 rounded-xl bg-indigo-600 text-white text-sm font-semibold">Save New Time</button>
            </div>
          </form>
        </div>
      )}

      {/* Cancel Modal */}
      {cancelTarget && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4">
          <form onSubmit={handleCancel} className="bg-white rounded-2xl max-w-md w-full p-6 shadow-xl space-y-4">
            <h3 className="text-lg font-bold text-slate-900">Cancel Interview</h3>
            <p className="text-xs text-slate-600">Cancelling frees up this time slot for everyone.</p>
            <textarea required rows={3} value={cancelReason} onChange={(e) => setCancelReason(e.target.value)} placeholder="Why is this interview cancelled?" className="w-full px-3 py-2 rounded-xl border border-slate-300 text-sm" />
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setCancelTarget(null)} className="px-4 py-2 rounded-xl bg-slate-100 text-sm">Back</button>
              <button type="submit" className="px-4 py-2 rounded-xl bg-rose-600 text-white text-sm font-semibold">Yes, Cancel</button>
            </div>
          </form>
        </div>
      )}

      {/* Review Modal */}
      {feedbackTarget && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4">
          <form onSubmit={handleFeedback} className="bg-white rounded-2xl max-w-md w-full p-6 shadow-xl space-y-4">
            <h3 className="text-lg font-bold text-slate-900">Interview Review</h3>
            <div className="grid grid-cols-2 gap-3 text-xs">
              <div>
                <label className="block font-semibold mb-1">Technical (1-5)</label>
                <input type="number" min={1} max={5} value={fbTech} onChange={(e) => setFbTech(Number(e.target.value))} className="w-full px-2.5 py-1.5 rounded-lg border border-slate-300" />
              </div>
              <div>
                <label className="block font-semibold mb-1">Communication (1-5)</label>
                <input type="number" min={1} max={5} value={fbComm} onChange={(e) => setFbComm(Number(e.target.value))} className="w-full px-2.5 py-1.5 rounded-lg border border-slate-300" />
              </div>
              <div>
                <label className="block font-semibold mb-1">Problem Solving (1-5)</label>
                <input type="number" min={1} max={5} value={fbProb} onChange={(e) => setFbProb(Number(e.target.value))} className="w-full px-2.5 py-1.5 rounded-lg border border-slate-300" />
              </div>
              <div>
                <label className="block font-semibold mb-1">Overall Score (1-5)</label>
                <input type="number" min={1} max={5} value={fbOverall} onChange={(e) => setFbOverall(Number(e.target.value))} className="w-full px-2.5 py-1.5 rounded-lg border border-slate-300" />
              </div>
            </div>
            <div>
              <label className="block text-xs font-semibold mb-1">Decision</label>
              <select value={fbRec} onChange={(e) => setFbRec(e.target.value)} className="w-full px-3 py-2 rounded-xl border border-slate-300 text-sm">
                <option value="STRONG_HIRE">Strong Hire</option>
                <option value="ADVANCE">Move to Next Round</option>
                <option value="HOLD">Hold</option>
                <option value="NO_HIRE">Do Not Hire</option>
              </select>
            </div>
            <textarea rows={3} value={fbComments} onChange={(e) => setFbComments(e.target.value)} placeholder="Write interview notes..." className="w-full px-3 py-2 rounded-xl border border-slate-300 text-sm" />
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setFeedbackTarget(null)} className="px-4 py-2 rounded-xl bg-slate-100 text-sm">Cancel</button>
              <button type="submit" className="px-4 py-2 rounded-xl bg-indigo-600 text-white text-sm font-semibold">Save Review</button>
            </div>
          </form>
        </div>
      )}

      {/* Busy Times Modal */}
      {showAvailability && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4">
          <div className="bg-white rounded-2xl max-w-lg w-full p-6 shadow-xl space-y-4">
            <div className="flex justify-between items-center">
              <h3 className="text-lg font-bold text-slate-900">Your Busy Times</h3>
              <button onClick={() => setShowAvailability(false)} className="text-xs font-semibold text-slate-500">Close</button>
            </div>
            <form onSubmit={handleAddAvailability} className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs">
              <input type="datetime-local" required value={availStart} onChange={(e) => setAvailStart(e.target.value)} className="px-3 py-2 rounded-xl border border-slate-300" />
              <input type="datetime-local" required value={availEnd} onChange={(e) => setAvailEnd(e.target.value)} className="px-3 py-2 rounded-xl border border-slate-300" />
              <input value={availReason} onChange={(e) => setAvailReason(e.target.value)} placeholder="Reason (e.g., Class or Meeting)" className="sm:col-span-2 px-3 py-2 rounded-xl border border-slate-300" />
              <button type="submit" className="sm:col-span-2 py-2 rounded-xl bg-indigo-600 text-white font-semibold">Add Busy Time</button>
            </form>
            <div className="space-y-2 max-h-48 overflow-y-auto text-xs">
              {availability.map((av) => (
                <div key={av.id} className="flex items-center justify-between p-2.5 rounded-xl bg-slate-50 border border-slate-200">
                  <div>
                    <div className="font-semibold">{new Date(av.startTime).toLocaleString()} to {new Date(av.endTime).toLocaleString()}</div>
                    <div className="text-slate-500">{av.reason || 'Busy'}</div>
                  </div>
                  <button onClick={() => handleDeleteAvailability(av.id)} className="text-rose-600 font-semibold">Remove</button>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
