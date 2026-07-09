interface AlertProps {
  kind: "error" | "success" | "info";
  message: string;
}

const kindClasses = {
  error: "bg-red-50 text-red-700 border-red-200",
  success: "bg-green-50 text-green-700 border-green-200",
  info: "bg-blue-50 text-blue-700 border-blue-200",
};

export function Alert({ kind, message }: AlertProps) {
  return (
    <div className={`mb-4 rounded-lg border px-4 py-3 text-sm ${kindClasses[kind]}`}>
      {message}
    </div>
  );
}
