FROM nginx:1.27-alpine-otel
RUN sed -i '1i load_module modules/ngx_otel_module.so;' /etc/nginx/nginx.conf
COPY nginx.conf /etc/nginx/conf.d/default.conf
