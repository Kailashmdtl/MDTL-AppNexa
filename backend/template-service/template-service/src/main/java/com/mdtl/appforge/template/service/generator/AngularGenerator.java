package com.mdtl.appforge.template.service.generator;

import com.mdtl.appforge.template.constants.FieldType;
import com.mdtl.appforge.template.dto.request.FieldDefinition;
import com.mdtl.appforge.template.dto.request.RelationDefinition;
import com.mdtl.appforge.template.dto.response.GeneratedFile;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/** Angular (standalone components, signals, reactive forms): model, service, list and form component per entity. */
@Component
public class AngularGenerator {

    public static final String ROOT = "frontend/src/app/generated/";

    public List<GeneratedFile> generate(ModelSupport model) {
        List<GeneratedFile> files = new ArrayList<>();
        for (EntityModel m : model.entities()) {
            String k = Naming.kebab(m.name());
            String dir = ROOT + k + "/";
            files.add(ts(dir + k + ".model.ts", modelTs(m)));
            files.add(ts(dir + k + ".service.ts", serviceTs(m)));
            files.add(ts(dir + k + "-list.component.ts", listComponent(m)));
            files.add(ts(dir + k + "-form.component.ts", formComponent(m)));
        }
        return files;
    }

    private static GeneratedFile ts(String path, String content) {
        return new GeneratedFile(path, "angular", content);
    }

    static String tsType(FieldDefinition f) {
        return switch (f.type()) {
            case STRING, TEXT, DATE, DATETIME -> "string";
            case INTEGER, LONG, DECIMAL -> "number";
            case BOOLEAN -> "boolean";
            case ENUM -> f.enumValues() == null || f.enumValues().isEmpty() ? "string"
                    : String.join(" | ", f.enumValues().stream().map(v -> "'" + v + "'").toList());
        };
    }

    private String modelTs(EntityModel m) {
        StringBuilder sb = new StringBuilder("export interface ").append(m.name()).append(" {\n  id?: number;\n");
        for (FieldDefinition f : m.fields()) {
            sb.append("  ").append(f.name()).append(f.required() ? "" : "?").append(": ").append(tsType(f))
                    .append(f.required() ? "" : " | null").append(";\n");
        }
        for (RelationDefinition r : ModelSupport.toOne(m)) {
            sb.append("  ").append(r.name()).append("Id?: number | null;\n");
        }
        sb.append("  createdAt?: string;\n  updatedAt?: string;\n}\n\n");
        sb.append("export interface Page<T> {\n  content: T[];\n  totalElements: number;\n  totalPages: number;\n")
                .append("  number: number;\n  size: number;\n}\n");
        return sb.toString();
    }

    private String serviceTs(EntityModel m) {
        String n = m.name();
        String k = Naming.kebab(n);
        return "import { Injectable, inject } from '@angular/core';\n"
                + "import { HttpClient, HttpParams } from '@angular/common/http';\n"
                + "import { Observable } from 'rxjs';\n"
                + "import { " + n + ", Page } from './" + k + ".model';\n\n"
                + "@Injectable({ providedIn: 'root' })\n"
                + "export class " + n + "Service {\n"
                + "  private readonly http = inject(HttpClient);\n"
                + "  private readonly url = '" + ModelSupport.apiPath(m) + "';\n\n"
                + "  list(page = 0, size = 20): Observable<Page<" + n + ">> {\n"
                + "    const params = new HttpParams().set('page', page).set('size', size);\n"
                + "    return this.http.get<Page<" + n + ">>(this.url, { params });\n  }\n\n"
                + "  get(id: number): Observable<" + n + "> {\n"
                + "    return this.http.get<" + n + ">(`${this.url}/${id}`);\n  }\n\n"
                + "  create(body: " + n + "): Observable<" + n + "> {\n"
                + "    return this.http.post<" + n + ">(this.url, body);\n  }\n\n"
                + "  update(id: number, body: " + n + "): Observable<" + n + "> {\n"
                + "    return this.http.put<" + n + ">(`${this.url}/${id}`, body);\n  }\n\n"
                + "  delete(id: number): Observable<void> {\n"
                + "    return this.http.delete<void>(`${this.url}/${id}`);\n  }\n}\n";
    }

    private String listComponent(EntityModel m) {
        String n = m.name();
        String k = Naming.kebab(n);
        StringBuilder head = new StringBuilder();
        StringBuilder cells = new StringBuilder();
        for (FieldDefinition f : m.fields()) {
            if (f.type() == FieldType.TEXT) {
                continue;
            }
            head.append("          <th>").append(Naming.label(f.name())).append("</th>\n");
            cells.append("            <td>{{ row.").append(f.name()).append(" }}</td>\n");
        }
        return "import { Component, OnInit, inject, signal } from '@angular/core';\n"
                + "import { RouterLink } from '@angular/router';\n"
                + "import { " + n + " } from './" + k + ".model';\n"
                + "import { " + n + "Service } from './" + k + ".service';\n\n"
                + "@Component({\n"
                + "  selector: 'af-" + k + "-list',\n"
                + "  standalone: true,\n"
                + "  imports: [RouterLink],\n"
                + "  template: `\n"
                + "    <div class=\"af-page-header\">\n"
                + "      <h2>" + Naming.label(Naming.plural(n)) + "</h2>\n"
                + "      <a routerLink=\"new\" class=\"af-btn af-btn-primary\">New " + Naming.label(n) + "</a>\n"
                + "    </div>\n"
                + "    <table class=\"af-table\">\n"
                + "      <thead>\n        <tr>\n          <th>ID</th>\n" + head + "          <th></th>\n"
                + "        </tr>\n      </thead>\n"
                + "      <tbody>\n"
                + "        @for (row of rows(); track row.id) {\n"
                + "          <tr>\n            <td>{{ row.id }}</td>\n" + cells
                + "            <td>\n"
                + "              <a [routerLink]=\"[row.id]\">Edit</a>\n"
                + "              <button type=\"button\" (click)=\"remove(row)\">Delete</button>\n"
                + "            </td>\n          </tr>\n"
                + "        } @empty {\n          <tr><td colspan=\"99\">No records</td></tr>\n        }\n"
                + "      </tbody>\n    </table>\n"
                + "    <div class=\"af-pager\">\n"
                + "      <button type=\"button\" [disabled]=\"page() === 0\" (click)=\"load(page() - 1)\">Previous</button>\n"
                + "      <span>Page {{ page() + 1 }} of {{ totalPages() || 1 }}</span>\n"
                + "      <button type=\"button\" [disabled]=\"page() + 1 >= totalPages()\" (click)=\"load(page() + 1)\">Next</button>\n"
                + "    </div>\n"
                + "  `,\n"
                + "})\n"
                + "export class " + n + "ListComponent implements OnInit {\n"
                + "  private readonly service = inject(" + n + "Service);\n"
                + "  readonly rows = signal<" + n + "[]>([]);\n"
                + "  readonly page = signal(0);\n"
                + "  readonly totalPages = signal(0);\n\n"
                + "  ngOnInit(): void {\n    this.load(0);\n  }\n\n"
                + "  load(page: number): void {\n"
                + "    this.service.list(page).subscribe(p => {\n"
                + "      this.rows.set(p.content);\n"
                + "      this.page.set(p.number);\n"
                + "      this.totalPages.set(p.totalPages);\n"
                + "    });\n  }\n\n"
                + "  remove(row: " + n + "): void {\n"
                + "    if (row.id != null && confirm('Delete this " + Naming.label(n).toLowerCase() + "?')) {\n"
                + "      this.service.delete(row.id).subscribe(() => this.load(this.page()));\n"
                + "    }\n  }\n}\n";
    }

    private String formComponent(EntityModel m) {
        String n = m.name();
        String k = Naming.kebab(n);
        StringBuilder controls = new StringBuilder();
        StringBuilder inputs = new StringBuilder();
        for (FieldDefinition f : m.fields()) {
            List<String> validators = new ArrayList<>();
            if (f.required()) {
                validators.add("Validators.required");
            }
            if (f.minLength() != null) {
                validators.add("Validators.minLength(" + f.minLength() + ")");
            }
            if (f.maxLength() != null) {
                validators.add("Validators.maxLength(" + f.maxLength() + ")");
            }
            if (f.pattern() != null) {
                validators.add("Validators.pattern('" + ModelSupport.singleQuoted(f.pattern()) + "')");
            }
            if (f.min() != null) {
                validators.add("Validators.min(" + f.min().toPlainString() + ")");
            }
            if (f.max() != null) {
                validators.add("Validators.max(" + f.max().toPlainString() + ")");
            }
            String initial = f.type() == FieldType.BOOLEAN ? "false" : "null";
            controls.append("    ").append(f.name()).append(": [").append(initial).append(", [")
                    .append(String.join(", ", validators)).append("]],\n");
            inputs.append(input(f));
        }
        for (RelationDefinition r : ModelSupport.toOne(m)) {
            controls.append("    ").append(r.name()).append("Id: [null, [")
                    .append(r.required() ? "Validators.required" : "").append("]],\n");
            inputs.append("      <label>").append(Naming.label(r.name())).append(" (id)\n")
                    .append("        <input type=\"number\" formControlName=\"").append(r.name())
                    .append("Id\" />\n      </label>\n");
        }
        return "import { Component, OnInit, inject, input, signal } from '@angular/core';\n"
                + "import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';\n"
                + "import { Router } from '@angular/router';\n"
                + "import { " + n + " } from './" + k + ".model';\n"
                + "import { " + n + "Service } from './" + k + ".service';\n\n"
                + "@Component({\n"
                + "  selector: 'af-" + k + "-form',\n"
                + "  standalone: true,\n"
                + "  imports: [ReactiveFormsModule],\n"
                + "  template: `\n"
                + "    <h2>{{ id() ? 'Edit' : 'New' }} " + Naming.label(n) + "</h2>\n"
                + "    <form [formGroup]=\"form\" (ngSubmit)=\"save()\" class=\"af-form\">\n"
                + inputs
                + "      @if (error()) {\n        <p class=\"af-error\">{{ error() }}</p>\n      }\n"
                + "      <button type=\"submit\" [disabled]=\"form.invalid || saving()\">Save</button>\n"
                + "      <button type=\"button\" (click)=\"back()\">Cancel</button>\n"
                + "    </form>\n"
                + "  `,\n"
                + "})\n"
                + "export class " + n + "FormComponent implements OnInit {\n"
                + "  /** Route parameter (withComponentInputBinding). */\n"
                + "  readonly id = input<string>();\n"
                + "  private readonly fb = inject(FormBuilder);\n"
                + "  private readonly service = inject(" + n + "Service);\n"
                + "  private readonly router = inject(Router);\n"
                + "  readonly saving = signal(false);\n"
                + "  readonly error = signal<string | null>(null);\n\n"
                + "  readonly form = this.fb.group({\n" + controls + "  });\n\n"
                + "  ngOnInit(): void {\n"
                + "    const id = Number(this.id());\n"
                + "    if (id) {\n"
                + "      this.service.get(id).subscribe(value => this.form.patchValue(value as never));\n"
                + "    }\n  }\n\n"
                + "  save(): void {\n"
                + "    if (this.form.invalid) {\n      this.form.markAllAsTouched();\n      return;\n    }\n"
                + "    this.saving.set(true);\n"
                + "    const body = this.form.getRawValue() as unknown as " + n + ";\n"
                + "    const id = Number(this.id());\n"
                + "    const call = id ? this.service.update(id, body) : this.service.create(body);\n"
                + "    call.subscribe({\n"
                + "      next: () => this.back(),\n"
                + "      error: err => {\n"
                + "        this.saving.set(false);\n"
                + "        this.error.set(err?.error?.message ?? 'Save failed');\n"
                + "      },\n"
                + "    });\n  }\n\n"
                + "  back(): void {\n    this.router.navigate(['" + "/" + Naming.kebab(Naming.plural(n)) + "']);\n  }\n}\n";
    }

    private static String input(FieldDefinition f) {
        String label = Naming.label(f.name()) + (f.required() ? " *" : "");
        String control = "formControlName=\"" + f.name() + "\"";
        String field = switch (f.type()) {
            case TEXT -> "<textarea " + control + " rows=\"4\"></textarea>";
            case INTEGER, LONG -> "<input type=\"number\" step=\"1\" " + control + " />";
            case DECIMAL -> "<input type=\"number\" step=\"any\" " + control + " />";
            case BOOLEAN -> "<input type=\"checkbox\" " + control + " />";
            case DATE -> "<input type=\"date\" " + control + " />";
            case DATETIME -> "<input type=\"datetime-local\" " + control + " />";
            case ENUM -> {
                StringBuilder sb = new StringBuilder("<select " + control + ">\n          <option [ngValue]=\"null\">-</option>\n");
                for (String v : f.enumValues() == null ? List.<String>of() : f.enumValues()) {
                    sb.append("          <option value=\"").append(v).append("\">").append(v).append("</option>\n");
                }
                yield sb.append("        </select>").toString();
            }
            case STRING -> "<input type=\"text\" " + control + " />";
        };
        return "      <label>" + label + "\n        " + field + "\n      </label>\n";
    }
}
