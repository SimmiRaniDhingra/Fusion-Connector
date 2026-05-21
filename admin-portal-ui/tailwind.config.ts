import type { Config } from 'tailwindcss'

const config: Config = {
  content: [
    './src/pages/**/*.{js,ts,jsx,tsx,mdx}',
    './src/components/**/*.{js,ts,jsx,tsx,mdx}',
    './src/app/**/*.{js,ts,jsx,tsx,mdx}',
  ],
  theme: {
    extend: {
      colors: {
        foxit: {
          orange: '#FF5F00',
          'orange-hover': '#E55400',
          'light-orange': '#FFF0E7',
          shadowberry: '#541C59',
          eclipse: '#0E0C36',
          'eclipse-light': '#1A1750',
          'dark-purple': '#401842',
        },
      },
      fontFamily: {
        barlow: ['Barlow', 'sans-serif'],
        'open-sans': ['"Open Sans"', 'Tahoma', 'sans-serif'],
      },
    },
  },
  plugins: [],
}

export default config
