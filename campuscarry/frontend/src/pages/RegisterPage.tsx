import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { Link, useNavigate } from "react-router-dom";
import { useRegister } from "@/hooks/useAuth";
import { extractErrorMessage } from "@/lib/errors";

const registerSchema = z.object({
  fullName: z.string().min(1, "Full name is required").max(150, "Full name is too long"),
  email: z.string().min(1, "Email is required").email("Enter a valid email address"),
  password: z
    .string()
    .min(8, "Password must be at least 8 characters")
    .regex(/[a-z]/, "Include at least one lowercase letter")
    .regex(/[A-Z]/, "Include at least one uppercase letter")
    .regex(/\d/, "Include at least one digit"),
  phone: z
    .string()
    .regex(/^\+?[0-9]{7,15}$/, "Enter a valid phone number")
    .optional()
    .or(z.literal("")),
  campusId: z.string().max(100, "Campus name is too long").optional().or(z.literal("")),
});

type RegisterFormValues = z.infer<typeof registerSchema>;

export default function RegisterPage() {
  const navigate = useNavigate();
  const registerMutation = useRegister();

  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<RegisterFormValues>({ resolver: zodResolver(registerSchema) });

  const onSubmit = (values: RegisterFormValues) => {
    registerMutation.mutate(
      {
        fullName: values.fullName,
        email: values.email,
        password: values.password,
        phone: values.phone || undefined,
        campusId: values.campusId || undefined,
      },
      {
        onSuccess: () => navigate("/verify", { replace: true }),
      }
    );
  };

  return (
    <div className="flex min-h-[calc(100vh-4rem)] items-center justify-center bg-gray-50 px-4 py-12">
      <div className="w-full max-w-md rounded-2xl bg-white p-8 shadow-card">
        <h1 className="text-2xl font-semibold text-gray-900">Create your account</h1>
        <p className="mt-1 text-sm text-gray-500">
          Join CampusCarry to request or fulfil city-to-campus errands.
        </p>

        <form className="mt-6 space-y-4" onSubmit={handleSubmit(onSubmit)} noValidate>
          <div>
            <label htmlFor="fullName" className="block text-sm font-medium text-gray-700">
              Full name
            </label>
            <input
              id="fullName"
              type="text"
              autoComplete="name"
              className={inputClasses(Boolean(errors.fullName))}
              {...register("fullName")}
            />
            {errors.fullName && <p className="mt-1 text-sm text-danger-600">{errors.fullName.message}</p>}
          </div>

          <div>
            <label htmlFor="email" className="block text-sm font-medium text-gray-700">
              Email
            </label>
            <input
              id="email"
              type="email"
              autoComplete="email"
              className={inputClasses(Boolean(errors.email))}
              {...register("email")}
            />
            {errors.email && <p className="mt-1 text-sm text-danger-600">{errors.email.message}</p>}
          </div>

          <div>
            <label htmlFor="password" className="block text-sm font-medium text-gray-700">
              Password
            </label>
            <input
              id="password"
              type="password"
              autoComplete="new-password"
              className={inputClasses(Boolean(errors.password))}
              {...register("password")}
            />
            {errors.password && <p className="mt-1 text-sm text-danger-600">{errors.password.message}</p>}
            <p className="mt-1 text-xs text-gray-400">
              At least 8 characters, with an uppercase letter, a lowercase letter, and a digit.
            </p>
          </div>

          <div className="grid grid-cols-2 gap-4">
            <div>
              <label htmlFor="phone" className="block text-sm font-medium text-gray-700">
                Phone <span className="text-gray-400">(optional)</span>
              </label>
              <input
                id="phone"
                type="tel"
                autoComplete="tel"
                className={inputClasses(Boolean(errors.phone))}
                {...register("phone")}
              />
              {errors.phone && <p className="mt-1 text-sm text-danger-600">{errors.phone.message}</p>}
            </div>

            <div>
              <label htmlFor="campusId" className="block text-sm font-medium text-gray-700">
                Campus <span className="text-gray-400">(optional)</span>
              </label>
              <input
                id="campusId"
                type="text"
                className={inputClasses(Boolean(errors.campusId))}
                {...register("campusId")}
              />
              {errors.campusId && <p className="mt-1 text-sm text-danger-600">{errors.campusId.message}</p>}
            </div>
          </div>

          {registerMutation.isError && (
            <p className="rounded-lg bg-danger-500/10 px-3 py-2 text-sm text-danger-600">
              {extractErrorMessage(registerMutation.error)}
            </p>
          )}

          <button
            type="submit"
            disabled={registerMutation.isPending}
            className="w-full rounded-xl bg-brand-600 px-4 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-brand-700 disabled:cursor-not-allowed disabled:opacity-60"
          >
            {registerMutation.isPending ? "Creating account..." : "Create account"}
          </button>
        </form>

        <p className="mt-6 text-center text-sm text-gray-500">
          Already have an account?{" "}
          <Link to="/login" className="font-medium text-brand-600 hover:text-brand-700">
            Sign in
          </Link>
        </p>
      </div>
    </div>
  );
}

function inputClasses(hasError: boolean): string {
  return `mt-1 block w-full rounded-xl border px-3 py-2 text-sm shadow-sm focus:outline-none focus:ring-2 ${
    hasError ? "border-danger-500 focus:ring-danger-500" : "border-gray-300 focus:ring-brand-500"
  }`;
}
