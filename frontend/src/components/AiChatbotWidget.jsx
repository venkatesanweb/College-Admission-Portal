import { useState, useRef, useEffect } from 'react';
import { FiCpu, FiX, FiSend, FiMinimize2, FiMessageCircle } from 'react-icons/fi';
import API from '../api/axiosConfig';

const AiChatbotWidget = () => {
  const [isOpen, setIsOpen] = useState(false);
  const [messages, setMessages] = useState([
    {
      id: 'welcome',
      role: 'assistant',
      content: 'Hello! 🎓 I am your AI Admission Assistant. How can I help you today?',
      time: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
    }
  ]);
  const [inputMessage, setInputMessage] = useState('');
  const [loading, setLoading] = useState(false);
  const messagesEndRef = useRef(null);

  useEffect(() => {
    if (isOpen) {
      messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
    }
  }, [messages, isOpen, loading]);

  const handleSendMessage = async (e) => {
    e.preventDefault();
    if (!inputMessage.trim() || loading) return;

    const userMsg = {
      id: Date.now().toString(),
      role: 'user',
      content: inputMessage.trim(),
      time: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
    };

    setMessages(prev => [...prev, userMsg]);
    const currentPrompt = inputMessage.trim();
    setInputMessage('');
    setLoading(true);

    try {
      const historyPayload = messages.slice(-6).map(m => ({
        role: m.role,
        content: m.content
      }));

      const res = await API.post('/ai/chat', {
        collegeName: 'College Admission Portal',
        question: currentPrompt,
        messages: historyPayload
      });

      const aiReply = res.data?.data || res.data?.message || 'I could not process that request. Please try again.';

      setMessages(prev => [
        ...prev,
        {
          id: (Date.now() + 1).toString(),
          role: 'assistant',
          content: aiReply,
          time: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
        }
      ]);
    } catch (err) {
      setMessages(prev => [
        ...prev,
        {
          id: (Date.now() + 1).toString(),
          role: 'assistant',
          content: 'Sorry, I encountered an issue connecting to the AI assistant.',
          time: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
        }
      ]);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div style={{ position: 'fixed', bottom: 24, right: 24, zIndex: 9999 }}>
      {!isOpen ? (
        <div style={{ position: 'relative' }}>
          <button
            onClick={() => setIsOpen(true)}
            style={{
              width: 60,
              height: 60,
              borderRadius: '50%',
              background: 'linear-gradient(135deg, #6366f1 0%, #a855f7 100%)',
              color: '#ffffff',
              border: '2px solid rgba(255, 255, 255, 0.2)',
              boxShadow: '0 8px 25px rgba(99, 102, 241, 0.5), 0 0 15px rgba(168, 85, 247, 0.4)',
              cursor: 'pointer',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              transition: 'all 0.3s cubic-bezier(0.175, 0.885, 0.32, 1.275)'
            }}
            title="Ask AI Admission Assistant"
            className="ai-widget-trigger-round"
          >
            <FiCpu size={28} />
          </button>
          {/* Online green indicator dot */}
          <span
            style={{
              position: 'absolute',
              top: 2,
              right: 2,
              width: 14,
              height: 14,
              backgroundColor: '#10b981',
              borderRadius: '50%',
              border: '2.5px solid #111827',
              boxShadow: '0 0 8px #10b981'
            }}
          />
        </div>
      ) : (
        <div
          style={{
            width: 360,
            height: 490,
            backgroundColor: '#181825',
            borderRadius: 20,
            boxShadow: '0 16px 40px rgba(0, 0, 0, 0.6), 0 0 20px rgba(99, 102, 241, 0.25)',
            border: '1px solid rgba(255, 255, 255, 0.12)',
            display: 'flex',
            flexDirection: 'column',
            overflow: 'hidden',
            animation: 'fadeInUp 0.25s cubic-bezier(0.16, 1, 0.3, 1)'
          }}
        >
          {/* Header */}
          <div
            style={{
              padding: '14px 18px',
              background: 'linear-gradient(135deg, #6366f1 0%, #a855f7 100%)',
              color: '#ffffff',
              display: 'flex',
              justify: 'space-between',
              alignItems: 'center'
            }}
          >
            <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
              <div
                style={{
                  width: 38,
                  height: 38,
                  borderRadius: '50%',
                  backgroundColor: 'rgba(255,255,255,0.2)',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center'
                }}
              >
                <FiCpu size={20} />
              </div>
              <div>
                <h4 style={{ margin: 0, fontSize: '0.95rem', fontWeight: 700 }}>AI Admission Assistant</h4>
                <span style={{ fontSize: '0.73rem', opacity: 0.9, display: 'flex', alignItems: 'center', gap: 4 }}>
                  <span style={{ width: 6, height: 6, borderRadius: '50%', backgroundColor: '#10b981', display: 'inline-block' }} />
                  Online • Powered by Groq AI
                </span>
              </div>
            </div>
            <button
              onClick={() => setIsOpen(false)}
              style={{
                background: 'rgba(255,255,255,0.15)',
                border: 'none',
                color: '#fff',
                width: 32,
                height: 32,
                borderRadius: '50%',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                cursor: 'pointer',
                transition: 'background 0.2s'
              }}
            >
              <FiX size={18} />
            </button>
          </div>

          {/* Messages List */}
          <div style={{ flex: 1, padding: 16, overflowY: 'auto', display: 'flex', flexDirection: 'column', gap: 12 }}>
            {messages.map(m => (
              <div
                key={m.id}
                style={{
                  alignSelf: m.role === 'user' ? 'flex-end' : 'flex-start',
                  maxWidth: '84%',
                  padding: '11px 15px',
                  borderRadius: 16,
                  fontSize: '0.88rem',
                  lineHeight: 1.45,
                  backgroundColor: m.role === 'user' ? '#6366f1' : '#262636',
                  color: '#ffffff',
                  borderBottomRightRadius: m.role === 'user' ? 4 : 16,
                  borderBottomLeftRadius: m.role === 'assistant' ? 4 : 16,
                  boxShadow: m.role === 'user' ? '0 4px 12px rgba(99, 102, 241, 0.3)' : '0 2px 8px rgba(0,0,0,0.2)'
                }}
              >
                <div>{m.content}</div>
                <div style={{ fontSize: '0.68rem', opacity: 0.65, marginTop: 5, textAlign: 'right' }}>{m.time}</div>
              </div>
            ))}
            {loading && (
              <div style={{ alignSelf: 'flex-start', padding: '11px 15px', backgroundColor: '#262636', borderRadius: 16, color: '#a0a0b0', fontSize: '0.85rem' }}>
                AI is typing...
              </div>
            )}
            <div ref={messagesEndRef} />
          </div>

          {/* Input Area */}
          <form onSubmit={handleSendMessage} style={{ padding: 12, borderTop: '1px solid rgba(255,255,255,0.08)', display: 'flex', gap: 8, backgroundColor: '#13131c' }}>
            <input
              type="text"
              placeholder="Ask AI anything..."
              value={inputMessage}
              onChange={e => setInputMessage(e.target.value)}
              style={{
                flex: 1,
                padding: '11px 16px',
                borderRadius: 24,
                border: '1px solid rgba(255,255,255,0.15)',
                backgroundColor: '#1f1f2e',
                color: '#fff',
                fontSize: '0.88rem',
                outline: 'none'
              }}
            />
            <button
              type="submit"
              disabled={!inputMessage.trim() || loading}
              style={{
                width: 40,
                height: 40,
                borderRadius: '50%',
                background: 'linear-gradient(135deg, #6366f1 0%, #a855f7 100%)',
                color: '#fff',
                border: 'none',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                cursor: 'pointer',
                opacity: !inputMessage.trim() || loading ? 0.5 : 1,
                boxShadow: '0 4px 12px rgba(99, 102, 241, 0.4)'
              }}
            >
              <FiSend size={16} />
            </button>
          </form>
        </div>
      )}
    </div>
  );
};

export default AiChatbotWidget;
