import { ShieldCheck, Trophy, Users } from 'lucide-react';
import heroStadiumImg from '../assets/hero-stadium.jpg';
import '../styles/auth.css';

const VISUAL_HIGHLIGHTS = [
  {
    icon: Users,
    text: 'Connect with verified players, captains, and local clubs',
  },
  {
    icon: Trophy,
    text: 'Organize league fixtures and knockout tournaments',
  },
  {
    icon: ShieldCheck,
    text: 'Unified matchday scheduling and squad management',
  },
];

export default function AuthLayout({
  badge = 'CricketHub Community',
  visualTitle = 'Your Cricket. Your Community.',
  visualSubtitle = 'Step onto the pitch with players, teams, and tournament organizers across your city.',
  title,
  subtitle,
  children,
}) {
  return (
    <section className="auth-section">
      <div className="container">
        <div className="auth-shell">
          <aside className="auth-visual" aria-label="CricketHub Highlights">
            <img
              src={heroStadiumImg}
              alt=""
              aria-hidden="true"
              className="auth-visual__bg"
            />
            <div className="auth-visual__overlay" aria-hidden="true" />

            <div className="auth-visual__top">
              <span className="auth-visual__badge">{badge}</span>
              <h2 className="auth-visual__title">{visualTitle}</h2>
              <p className="auth-visual__subtitle">{visualSubtitle}</p>
            </div>

            <div className="auth-visual__bottom">
              <ul className="auth-visual__highlights">
                {VISUAL_HIGHLIGHTS.map(({ icon: Icon, text }) => (
                  <li key={text} className="auth-visual__highlight">
                    <span className="auth-visual__highlight-icon" aria-hidden="true">
                      <Icon size={15} />
                    </span>
                    <span>{text}</span>
                  </li>
                ))}
              </ul>
            </div>
          </aside>

          <div className="auth-card">
            <div className="auth-card__header">
              <h1 className="auth-card__title">{title}</h1>
              {subtitle && <p className="auth-card__subtitle">{subtitle}</p>}
            </div>

            {children}
          </div>
        </div>
      </div>
    </section>
  );
}
