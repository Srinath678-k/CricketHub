import { Link } from 'react-router-dom';
import { Trophy, Globe, Share2, MessageSquare, Mail } from 'lucide-react';
import DemoLoginButton from './DemoLoginButton';
import '../styles/components.css';

const PLATFORM_LINKS = [
  { label: 'Home', to: '/' },
  { label: 'Explore Teams', to: '/teams' },
  { label: 'Matches', to: '/matches' },
  { label: 'Tournaments', to: '/tournaments' },
];

const COMMUNITY_LINKS = [
  { label: 'Find Players', to: '/players' },
  { label: 'Rankings & Leaders', to: '/rankings' },
  { label: 'Compare Players', to: '/compare' },
  { label: 'Host a Match', to: '/matches/create' },
];

const ACCOUNT_LINKS = [
  { label: 'Login', to: '/login' },
  { label: 'Register', to: '/register' },
];

const SOCIAL_ITEMS = [
  { label: 'Explore CricketHub', icon: Globe, to: '/' },
  { label: 'Rankings & Leaders', icon: Share2, to: '/rankings' },
  { label: 'Matches & Live Scores', icon: MessageSquare, to: '/matches' },
  { label: 'Account Recovery', icon: Mail, to: '/forgot-password' },
];

export default function Footer() {
  const currentYear = new Date().getFullYear();

  return (
    <footer className="footer">
      <div className="container">
        <div className="footer__grid">
          <div>
            <Link to="/" className="navbar__brand" aria-label="CricketHub Home">
              <span className="navbar__logo-mark" aria-hidden="true">
                <Trophy size={20} strokeWidth={2.4} />
              </span>
              <span>
                Cricket<span className="navbar__brand-accent">Hub</span>
              </span>
            </Link>
            <p className="footer__brand-desc">
              Connecting cricket players, club captains, and tournament organizers on one unified
              matchday platform.
            </p>
            <div className="footer__socials" aria-label="Quick Links">
              {SOCIAL_ITEMS.map(({ label, icon: Icon, to }) => (
                <Link
                  key={label}
                  to={to}
                  className="footer__social-link"
                  aria-label={label}
                  title={label}
                >
                  <Icon size={17} />
                </Link>
              ))}
            </div>
          </div>

          <div>
            <h3 className="footer__col-title">Platform</h3>
            <ul className="footer__link-list">
              {PLATFORM_LINKS.map((link) => (
                <li key={link.label}>
                  <Link to={link.to} className="footer__link">
                    {link.label}
                  </Link>
                </li>
              ))}
            </ul>
          </div>

          <div>
            <h3 className="footer__col-title">Community</h3>
            <ul className="footer__link-list">
              {COMMUNITY_LINKS.map((link) => (
                <li key={link.label}>
                  <Link to={link.to} className="footer__link">
                    {link.label}
                  </Link>
                </li>
              ))}
            </ul>
          </div>

          <div>
            <h3 className="footer__col-title">Account</h3>
            <ul className="footer__link-list">
              {ACCOUNT_LINKS.map((link) => (
                <li key={link.label}>
                  <Link to={link.to} className="footer__link">
                    {link.label}
                  </Link>
                </li>
              ))}
              <li>
                <DemoLoginButton variant="link" label="Try Demo" />
              </li>
            </ul>
          </div>
        </div>

        <div className="footer__bottom">
          <p>&copy; {currentYear} CricketHub. All rights reserved.</p>
          <p>
            Designed &amp; built by Srinath &bull;{' '}
            <a
              href="https://github.com/srinath678-k"
              target="_blank"
              rel="noopener noreferrer"
              className="auth-link"
            >
              GitHub
            </a>{' '}
            &bull;{' '}
            <a
              href="https://www.linkedin.com/in/srinath007"
              target="_blank"
              rel="noopener noreferrer"
              className="auth-link"
            >
              LinkedIn
            </a>
          </p>
        </div>
      </div>
    </footer>
  );
}
