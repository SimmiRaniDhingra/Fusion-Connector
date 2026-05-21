export default function LoginPage() {
  return (
    <div className="flex min-h-screen items-center justify-center bg-foxit-eclipse">
      <div className="bg-white rounded-xl p-10 w-full max-w-md text-center shadow-xl">
        {/* Foxit wordmark */}
        <div className="mb-8">
          <span className="text-foxit-orange font-barlow font-bold text-4xl tracking-wide">
            foxit
          </span>
          <p className="mt-1 text-gray-500 text-sm font-open-sans">IMS Admin Portal</p>
        </div>

        <h1 className="text-xl font-semibold text-foxit-eclipse font-barlow mb-6">
          Sign in to your account
        </h1>

        <button
          type="button"
          className="btn-primary w-full"
        >
          Sign in with SSO
        </button>

        <p className="mt-6 text-xs text-gray-400 font-open-sans">
          Authorized Foxit personnel only
        </p>
      </div>
    </div>
  )
}
