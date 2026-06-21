import { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import API from '../api/axiosConfig';
import { toast } from 'react-toastify';
import { FiBookOpen, FiArrowRight } from 'react-icons/fi';

const CollegeLandingPage = () => {
  const { slug } = useParams();
  const navigate = useNavigate();
  const [college, setCollege] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const fetchCollege = async () => {
      try {
        const res = await API.get(`/public/colleges/${slug}`);
        setCollege(res.data.data);
      } catch (err) {
        toast.error('College not found');
        navigate('/');
      } finally {
        setLoading(false);
      }
    };
    fetchCollege();
  }, [slug, navigate]);

  if (loading) {
    return <div style={{ display: 'flex', justifyContent: 'center', alignItems: 'center', height: '100vh' }}>
      <div className="spinner"></div>
    </div>;
  }

  if (!college) return null;

  const handleApply = () => {
    // Navigate to /apply with the collegeName as a query param
    navigate(`/student/apply?collegeName=${encodeURIComponent(college.name)}`);
  };

  return (
    <div style={{ minHeight: '100vh', display: 'flex', flexDirection: 'column', backgroundColor: 'var(--bg-primary)' }}>
      {/* Header */}
      <header style={{ padding: '24px 48px', borderBottom: '1px solid var(--border-color)', display: 'flex', justifyContent: 'space-between', alignItems: 'center', backgroundColor: 'var(--bg-glass)', backdropFilter: 'blur(10px)' }}>
        <h2 style={{ color: 'var(--accent-primary)', display: 'flex', alignItems: 'center', gap: 12 }}>
          <FiBookOpen size={28} /> {college.name}
        </h2>
        <button onClick={handleApply} className="btn btn-primary" style={{ display: 'flex', alignItems: 'center', gap: 8, padding: '12px 24px', borderRadius: '30px' }}>
          Apply Now <FiArrowRight />
        </button>
      </header>

      {/* Main Banner */}
      <main style={{ flex: 1, display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center', padding: '48px 24px', textAlign: 'center' }}>
        <div style={{ maxWidth: '800px' }}>
          <h1 style={{ fontSize: '3rem', fontWeight: 800, marginBottom: '24px', lineHeight: 1.2 }}>
            Welcome to <span style={{ color: 'var(--accent-primary)' }}>{college.name}</span>
          </h1>
          <p style={{ fontSize: '1.2rem', color: 'var(--text-secondary)', marginBottom: '40px', lineHeight: 1.6 }}>
            {college.description || 'Join us to build a better future. Explore our diverse programs, experienced faculty, and world-class campus facilities designed to help you excel.'}
          </p>
          
          <div style={{ display: 'flex', gap: '24px', justifyContent: 'center' }}>
            <button onClick={handleApply} className="btn btn-primary btn-lg" style={{ display: 'flex', alignItems: 'center', gap: '12px', padding: '16px 36px', fontSize: '1.1rem', borderRadius: '30px', boxShadow: 'var(--shadow-md)' }}>
              Start Application <FiArrowRight size={20} />
            </button>
          </div>
        </div>
      </main>

      {/* Footer */}
      <footer style={{ padding: '24px', textAlign: 'center', borderTop: '1px solid var(--border-color)', color: 'var(--text-muted)', fontSize: '0.9rem' }}>
        &copy; {new Date().getFullYear()} {college.name} Admission Portal. All rights reserved.
      </footer>
    </div>
  );
};

export default CollegeLandingPage;
