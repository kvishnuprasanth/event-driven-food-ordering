import type { Config } from 'tailwindcss';

// Colors resolve to CSS variables in globals.css so light/dark share one palette
const token = (name: string) => `hsl(var(--${name}) / <alpha-value>)`;

const preset: Partial<Config> = {
  darkMode: 'class',
  theme: {
    container: { center: true, padding: '1rem', screens: { '2xl': '1200px' } },
    extend: {
      fontFamily: { sans: ['Inter', 'system-ui', 'sans-serif'] },
      colors: {
        background: token('background'),
        foreground: token('foreground'),
        card: { DEFAULT: token('card'), foreground: token('card-foreground') },
        muted: { DEFAULT: token('muted'), foreground: token('muted-foreground') },
        primary: { DEFAULT: token('primary'), foreground: token('primary-foreground') },
        success: token('success'),
        warning: token('warning'),
        danger: token('danger'),
        border: token('border'),
        ring: token('ring'),
      },
      borderRadius: { lg: '0.75rem', xl: '1rem', '2xl': '1.25rem' },
    },
  },
};

export default preset;
