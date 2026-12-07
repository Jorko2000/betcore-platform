import React from 'react';
import ReactDOM from 'react-dom/client';
import App from './App';
import './style.css';

class AppErrorBoundary extends React.Component<React.PropsWithChildren, { hasError: boolean; details: string }> {
  state = { hasError: false, details: '' };

  static getDerivedStateFromError(error: Error) {
    return { hasError: true, details: error.message || 'An unexpected rendering error occurred.' };
  }

  componentDidCatch(error: Error, info: React.ErrorInfo) {
    console.error('BetCore UI rendering error:', error, info.componentStack);
  }

  render() {
    if (this.state.hasError) {
      return (
        <main className="fatal-error">
          <div className="fatal-error-card">
            <div className="fatal-brand">BETCORE · SPORTSBOOK ENGINE</div>
            <h1>The application could not render</h1>
            <p>The web server responded, but the React interface encountered an error.</p>
            <pre>{this.state.details}</pre>
            <p>Check the browser console and run <code>docker compose logs --tail=100 web-client</code>.</p>
            <button onClick={() => window.location.reload()}>Reload application</button>
          </div>
        </main>
      );
    }
    return this.props.children;
  }
}

const rootElement = document.getElementById('root');
if (!rootElement) {
  document.body.innerHTML = '<main style="padding:32px;color:#fff;background:#0b1020;font-family:Arial">BetCore could not find the application root element. Check web-client/index.html.</main>';
} else {
  ReactDOM.createRoot(rootElement).render(
    <React.StrictMode>
      <AppErrorBoundary>
        <App />
      </AppErrorBoundary>
    </React.StrictMode>
  );
}
