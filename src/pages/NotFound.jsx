import { Link } from 'react-router-dom';
import { Home as HomeIcon } from 'lucide-react';
import '../styles/home.css';

export default function NotFound() {
  return (
    <section className="not-found">
      <div className="container">
        <div className="not-found__code">404</div>
        <h1 className="not-found__title">Page Not Found</h1>
        <p className="not-found__desc">
          Looks like that delivery went out of the stadium. The page you are looking for does not
          exist or has been moved.
        </p>
        <Link to="/" className="btn btn-primary btn-lg">
          <HomeIcon size={18} />
          Back to Home
        </Link>
      </div>
    </section>
  );
}
