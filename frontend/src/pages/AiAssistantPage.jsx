import { useState, useEffect, useRef } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import API from '../api/axiosConfig';
import { toast } from 'react-toastify';
import { FiSend, FiArrowLeft, FiLogOut, FiCpu, FiUploadCloud, FiFileText, FiCheck, FiInfo } from 'react-icons/fi';

const AiAssistantPage = () => {
  const { user, logout, isStudent, isCollegeAdmin, isSuperAdmin, isAdmin } = useAuth();
  const navigate = useNavigate();

  const [colleges, setColleges] = useState([]);
  const [selectedCollege, setSelectedCollege] = useState('');
  const [pdfFile, setPdfFile] = useState(null);
  const [pdfBase64, setPdfBase64] = useState('');
  const [messages, setMessages] = useState([
    {
      id: 'welcome',
      role: 'assistant',
      content: isStudent
        ? 'Hello! I am your AI Admission Assistant 🎓. Ask me anything about admissions, courses, fees, or important dates!'
        : 'Hello! Please upload your college prospectus PDF on the left, select your college, and I will answer questions strictly from that document.',
      time: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
    }
  ]);
  const [inputMessage, setInputMessage] = useState('');
  const [loading, setLoading] = useState(false);
  const [uploadingPdf, setUploadingPdf] = useState(false);
  const messagesEndRef = useRef(null);
  const fileInputRef = useRef(null);

  useEffect(() => {
    fetchColleges();
    if (!isStudent) {
      fetchAiContext();
    }
  }, []);

  const fetchAiContext = async () => {
    try {
      const res = await API.get('/ai/context');
      if (res.data?.data) {
        const { pdfBase64, pdfFileName } = res.data.data;
        if (pdfBase64) {
          setPdfBase64(pdfBase64);
          setPdfFile({ name: pdfFileName || 'Active_Prospectus.pdf', size: 0, fromServer: true });
        }
      }
    } catch (err) {
      console.log('No context found', err);
    }
  };

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages, loading]);

  const fetchColleges = async () => {
    try {
      const res = await API.get('/courses');
      const coursesList = res.data.data || [];
      const collegeNames = Array.from(new Set(coursesList.map(c => c.collegeName))).filter(Boolean);
      const list = collegeNames.map((name, i) => ({ id: i, name }));
      if (list.length === 0) list.push({ id: 1, name: 'Central University' });
      setColleges(list);
      setSelectedCollege(list[0].name);
    } catch {
      setColleges([{ id: 1, name: 'Central University' }]);
      setSelectedCollege('Central University');
    }
  };

  const handleFileChange = (e) => {
    const file = e.target.files[0];
    if (!file) return;
    if (file.type !== 'application/pdf') { toast.error('Please upload a PDF file only.'); return; }
    if (file.size > 10 * 1024 * 1024) { toast.error('File size exceeds 10MB limit.'); return; }
    setPdfFile(file);
    const reader = new FileReader();
    reader.onload = (event) => {
      setPdfBase64(event.target.result);
      toast.success(`Prospectus "${file.name}" loaded successfully!`);
    };
    reader.onerror = () => toast.error('Failed to read PDF file.');
    reader.readAsDataURL(file);
  };

  const handleUploadPdf = async () => {
    if (!pdfFile || !pdfBase64 || pdfFile.fromServer) return;
    setUploadingPdf(true);
    try {
      const payload = {
        pdfBase64: pdfBase64,
        pdfFileName: pdfFile.name,
        collegeName: selectedCollege
      };
      await API.post('/ai/upload-context', payload);
      toast.success('Prospectus uploaded and processed successfully!');
      setPdfFile(prev => ({ ...prev, fromServer: true }));
    } catch (err) {
      toast.error(err.response?.data?.message || 'Failed to upload PDF');
    } finally {
      setUploadingPdf(false);
    }
  };

  const sendMessage = async (e) => {
    e.preventDefault();
    if (!inputMessage.trim()) return;

    const userMsg = {
      id: Date.now().toString(),
      role: 'user',
      content: inputMessage,
      time: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
    };

    setMessages(prev => [...prev, userMsg]);
    const currentQuestion = inputMessage;
    setInputMessage('');
    setLoading(true);

    try {
      const payload = {
        question: currentQuestion,
        collegeName: selectedCollege
      };
      const res = await API.post('/ai/chat', payload);
      setMessages(prev => [...prev, {
        id: (Date.now() + 1).toString(),
        role: 'assistant',
        content: res.data.data || 'Could not fetch a response.',
        time: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
      }]);
    } catch (err) {
      const errMsg = err.response?.data?.message || 'Error communicating with the AI Assistant server.';
      setMessages(prev => [...prev, {
        id: (Date.now() + 1).toString(),
        role: 'assistant',
        content: `⚠️ Error: ${errMsg}`,
        time: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
      }]);
    } finally {
      setLoading(false);
    }
  };

  const handleLogout = () => { logout(); navigate('/login'); };

  const getBackPath = () => {
    if (isStudent) return '/student/dashboard';
    if (isCollegeAdmin) return '/college-admin/dashboard';
    if (isSuperAdmin) return '/super-admin/dashboard';
    return '/admin/dashboard';
  };

  const chatReady = true;

  return (
    <div className="app-layout">
      {/* Sidebar */}
      <aside className="sidebar">
        <div className="sidebar-brand">
          <h2>🎓 Admission Portal</h2>
          <p>AI Assistant Panel</p>
        </div>
        <nav className="sidebar-nav">
          <Link to={getBackPath()} className="sidebar-link">
            <FiArrowLeft /> Back to Dashboard
          </Link>
          <div className="sidebar-link active">
            <FiCpu /> AI Admission Bot
          </div>
        </nav>
        <div className="sidebar-footer">
          <div style={{ padding: '0 16px', marginBottom: 12 }}>
            <p style={{ fontSize: '0.85rem', fontWeight: 600 }}>{user?.fullName}</p>
            <p style={{ fontSize: '0.75rem', color: 'var(--text-muted)' }}>{user?.email}</p>
          </div>
          <button className="sidebar-link" onClick={handleLogout}>
            <FiLogOut /> Logout
          </button>
        </div>
      </aside>

      {/* Main */}
      <main className="main-content" style={{ marginLeft: 260, display: 'flex', flexDirection: 'column', height: '100vh' }}>
        <header className="topbar">
          <h1 className="topbar-title">🤖 AI Admission Assistant</h1>
          <div style={{ display: 'flex', gap: 16, alignItems: 'center' }}>
            <span style={{ fontSize: '0.85rem', color: 'var(--text-secondary)' }}>Select College:</span>
            <div className="form-group" style={{ marginBottom: 0 }}>
              <select
                className="form-select"
                style={{ padding: '8px 32px 8px 16px', fontSize: '0.85rem', backgroundPosition: 'right 8px center', minWidth: 220 }}
                value={selectedCollege}
                onChange={(e) => setSelectedCollege(e.target.value)}
              >
                {colleges.map((c) => (
                  <option key={c.id} value={c.name}>{c.name}</option>
                ))}
              </select>
            </div>
          </div>
        </header>

        <div
          className="page-content"
          style={{
            flex: 1,
            display: 'grid',
            gridTemplateColumns: isStudent ? '1fr' : '320px 1fr',
            gap: 24,
            padding: 24,
            overflow: 'hidden',
            height: 'calc(100vh - 64px)'
          }}
        >
          {/* ── Upload panel (College Admin only) ── */}
          {!isStudent && (
            <div className="card" style={{ display: 'flex', flexDirection: 'column', gap: 20, height: '100%', overflowY: 'auto' }}>
              <div>
                <h3 style={{ fontSize: '1.1rem', fontWeight: 700, marginBottom: 8, display: 'flex', alignItems: 'center', gap: 8 }}>
                  <FiFileText color="var(--accent-primary)" /> Context PDF
                </h3>
                <p style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>
                  Upload the college syllabus, prospectus, or info PDF. The AI will answer questions strictly from this file.
                </p>
              </div>

              <div
                style={{
                  border: '2px dashed var(--border-color)',
                  borderRadius: 'var(--radius-md)',
                  padding: '24px 16px',
                  textAlign: 'center',
                  cursor: 'pointer',
                  background: pdfFile ? 'rgba(16, 185, 129, 0.03)' : 'var(--bg-input)',
                  borderColor: pdfFile ? 'var(--success)' : 'var(--border-color)',
                  transition: 'all 0.3s ease'
                }}
                onClick={() => fileInputRef.current.click()}
              >
                <input type="file" ref={fileInputRef} style={{ display: 'none' }} accept="application/pdf" onChange={handleFileChange} />
                <FiUploadCloud size={40} color={pdfFile ? 'var(--success)' : 'var(--accent-primary)'} style={{ marginBottom: 12 }} />
                <h4 style={{ fontSize: '0.9rem', fontWeight: 600, marginBottom: 4 }}>
                  {pdfFile ? 'Replace Prospectus PDF' : 'Upload College PDF'}
                </h4>
                <p style={{ fontSize: '0.75rem', color: 'var(--text-muted)' }}>PDF format up to 10MB</p>
              </div>

              {pdfFile && (
                <div style={{ background: 'var(--bg-secondary)', border: '1px solid var(--border-color)', borderRadius: 'var(--radius-sm)', padding: '12px 16px' }}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 10, marginBottom: 4 }}>
                    <FiFileText size={18} color="var(--success)" />
                    <span style={{ fontSize: '0.85rem', fontWeight: 600, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap', flex: 1 }}>
                      {pdfFile.name}
                    </span>
                  </div>
                  <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.75rem', color: 'var(--text-muted)', alignItems: 'center' }}>
                    <span>{pdfFile.size ? (pdfFile.size / (1024 * 1024)).toFixed(2) + ' MB' : 'Active'}</span>
                    {!pdfFile.fromServer ? (
                       <button className="btn btn-primary btn-sm" onClick={handleUploadPdf} disabled={uploadingPdf} style={{ padding: '4px 12px', fontSize: '0.75rem' }}>
                         {uploadingPdf ? 'Processing...' : 'Submit PDF'}
                       </button>
                    ) : (
                       <span style={{ color: 'var(--success)', fontWeight: 600, display: 'flex', alignItems: 'center', gap: 4 }}>
                         <FiCheck /> Active
                       </span>
                    )}
                  </div>
                </div>
              )}

              <div style={{ marginTop: 'auto', background: 'rgba(99, 102, 241, 0.05)', border: '1px solid var(--border-color)', borderRadius: 'var(--radius-md)', padding: 16 }}>
                <h4 style={{ fontSize: '0.85rem', fontWeight: 600, color: 'var(--accent-primary)', marginBottom: 8, display: 'flex', alignItems: 'center', gap: 6 }}>
                  <FiInfo /> Rules Applied
                </h4>
                <ul style={{ fontSize: '0.75rem', color: 'var(--text-secondary)', paddingLeft: 16, display: 'flex', flexDirection: 'column', gap: 6 }}>
                  <li>Answers strictly bound to the uploaded PDF.</li>
                  <li>Polite and helpful in both English and Tamil.</li>
                  <li>No external college information will be shared.</li>
                </ul>
              </div>

              {pdfBase64 && (
                <div style={{ marginTop: 'auto', display: 'flex', flexDirection: 'column', flex: 1 }}>
                  <h4 style={{ fontSize: '0.85rem', fontWeight: 600, color: 'var(--accent-primary)', marginBottom: 8 }}>
                    Current Prospectus PDF
                  </h4>
                  <div style={{ flex: 1, border: '1px solid var(--border-color)', borderRadius: 'var(--radius-md)', overflow: 'hidden', minHeight: 300 }}>
                    <object data={pdfBase64} type="application/pdf" width="100%" height="100%">
                      <p>Your browser does not support PDFs. <a href={pdfBase64} download={pdfFile?.name || 'prospectus.pdf'}>Download the PDF</a>.</p>
                    </object>
                  </div>
                </div>
              )}
            </div>
          )}

          {/* ── Chat panel (all roles) ── */}
          <div className="card" style={{ display: 'flex', flexDirection: 'column', padding: 0, overflow: 'hidden', height: '100%' }}>
            {/* Messages */}
            <div
              className="chat-messages"
              style={{ flex: 1, padding: 24, overflowY: 'auto', background: 'var(--bg-secondary)', display: 'flex', flexDirection: 'column', gap: 12 }}
            >
              {messages.map((msg) => (
                <div
                  key={msg.id}
                  style={{
                    alignSelf: msg.role === 'user' ? 'flex-end' : 'flex-start',
                    maxWidth: '75%',
                    background: msg.role === 'user' ? 'var(--accent-primary)' : 'var(--bg-card)',
                    color: msg.role === 'user' ? 'white' : 'var(--text-primary)',
                    border: msg.role === 'user' ? 'none' : '1px solid var(--border-color)',
                    borderRadius: 'var(--radius-lg)',
                    borderBottomRightRadius: msg.role === 'user' ? 4 : 'var(--radius-lg)',
                    borderBottomLeftRadius: msg.role === 'user' ? 'var(--radius-lg)' : 4,
                    padding: '16px 20px',
                    boxShadow: 'var(--shadow-sm)'
                  }}
                >
                  {msg.role === 'assistant' && (
                    <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 8 }}>
                      <span style={{ display: 'inline-flex', padding: 4, background: 'rgba(99, 102, 241, 0.15)', borderRadius: '50%' }}>
                        <FiCpu size={14} color="var(--accent-primary)" />
                      </span>
                      <strong style={{ fontSize: '0.8rem', color: 'var(--accent-primary)' }}>AI Assistant</strong>
                    </div>
                  )}
                  <div style={{ whiteSpace: 'pre-wrap', lineHeight: 1.6 }}>{msg.content}</div>
                  <span style={{ display: 'block', textAlign: 'right', fontSize: '0.7rem', color: msg.role === 'user' ? 'rgba(255,255,255,0.7)' : 'var(--text-muted)', marginTop: 8 }}>
                    {msg.time}
                  </span>
                </div>
              ))}

              {loading && (
                <div style={{ alignSelf: 'flex-start', background: 'var(--bg-card)', border: '1px solid var(--border-color)', padding: '16px 20px', borderRadius: 'var(--radius-lg)', borderBottomLeftRadius: 4 }}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 8 }}>
                    <span style={{ display: 'inline-flex', padding: 4, background: 'rgba(99, 102, 241, 0.15)', borderRadius: '50%' }}>
                      <FiCpu size={14} color="var(--accent-primary)" />
                    </span>
                    <strong style={{ fontSize: '0.8rem', color: 'var(--accent-primary)' }}>AI Assistant</strong>
                  </div>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                    <span className="spinner" style={{ width: 14, height: 14, borderWidth: '2px', display: 'inline-block' }}></span>
                    <span style={{ fontSize: '0.85rem', color: 'var(--text-secondary)' }}>Thinking...</span>
                  </div>
                </div>
              )}
              <div ref={messagesEndRef} />
            </div>

            {/* Input bar */}
            <form
              onSubmit={sendMessage}
              style={{ display: 'flex', gap: 12, padding: 20, background: 'var(--bg-glass)', borderTop: '1px solid var(--border-color)', alignItems: 'center' }}
            >
              <input
                type="text"
                className="form-input"
                style={{ flex: 1, borderRadius: '24px', padding: '14px 24px', background: 'var(--bg-input)' }}
                placeholder={
                  isStudent
                    ? 'Ask me anything about admissions, fees, or courses...'
                    : (pdfFile ? 'Ask me anything about the prospectus...' : '⚠️ Please upload a Prospectus PDF first...')
                }
                disabled={!chatReady || loading}
                value={inputMessage}
                onChange={(e) => setInputMessage(e.target.value)}
              />
              <button
                type="submit"
                className="btn btn-primary"
                style={{ borderRadius: '50%', width: 48, height: 48, padding: 0, flexShrink: 0 }}
                disabled={!chatReady || !inputMessage.trim() || loading}
              >
                <FiSend size={18} />
              </button>
            </form>
          </div>

        </div>
      </main>
    </div>
  );
};

export default AiAssistantPage;
