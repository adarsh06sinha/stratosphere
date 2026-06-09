{{- define "stratosphere.name" -}}{{ .Chart.Name }}{{- end -}}

{{- define "stratosphere.labels" -}}
app.kubernetes.io/name: {{ include "stratosphere.name" . }}
app.kubernetes.io/instance: {{ .Release.Name }}
app.kubernetes.io/managed-by: {{ .Release.Service }}
app.kubernetes.io/version: {{ .Chart.AppVersion | quote }}
app.kubernetes.io/part-of: stratosphere
helm.sh/chart: {{ printf "%s-%s" .Chart.Name .Chart.Version | quote }}
{{- end -}}
