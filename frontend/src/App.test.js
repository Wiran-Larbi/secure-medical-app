import { render } from '@testing-library/react';
import App from './App';
import { ContextProvider } from './store/ContextApi';

test('renders without crashing', () => {
  render(
    <ContextProvider>
      <App />
    </ContextProvider>
  );
});
