import type { NextConfig } from 'next'

const nextConfig: NextConfig = {
  // All API calls go through the backend — never expose imsApiKey to the browser
  env: {
    IMS_API_BASE_URL: process.env.IMS_API_BASE_URL ?? '',
    IMS_TENANT_ID: process.env.IMS_TENANT_ID ?? '',
  },
}

export default nextConfig
