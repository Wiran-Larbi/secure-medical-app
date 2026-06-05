// jest-dom adds custom jest matchers for asserting on DOM nodes.
// allows you to do things like:
// expect(element).toHaveTextContent(/react/i)
// learn more: https://github.com/testing-library/jest-dom
import '@testing-library/jest-dom';
import { TextEncoder, TextDecoder } from 'util';

global.TextEncoder = TextEncoder;
global.TextDecoder = TextDecoder;

jest.mock('swiper/react', () => ({
  Swiper: function Swiper({ children }) { return children; },
  SwiperSlide: function SwiperSlide({ children }) { return children; },
}), { virtual: true });

jest.mock('swiper/css', () => {}, { virtual: true });
jest.mock('swiper/css/effect-cards', () => {}, { virtual: true });
jest.mock('swiper/modules', () => ({ EffectCards: {} }), { virtual: true });

jest.mock('axios', () => {
  return {
    __esModule: true,
    default: {
      create: jest.fn(() => ({
        interceptors: {
          request: { use: jest.fn() },
          response: { use: jest.fn() },
        },
        get: jest.fn(),
        post: jest.fn(),
        put: jest.fn(),
        delete: jest.fn(),
        patch: jest.fn(),
      })),
      get: jest.fn(),
      post: jest.fn(),
      put: jest.fn(),
      delete: jest.fn(),
      patch: jest.fn(),
    }
  };
}, { virtual: true });
