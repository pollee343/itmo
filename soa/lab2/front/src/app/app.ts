import { Component, inject, OnInit, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import {
  Api,
  COLORS,
  COUNTRIES,
  CountResponse,
  errorMessage,
  Person,
  PersonInput,
  PersonPage,
  Query,
} from './api';

const emptyPerson = (): PersonInput => ({
  name: '',
  coordinates: { x: 0, y: 0 },
  height: 170,
  birthday: null,
  weight: null,
  nationality: 'SPAIN',
  hairColor: 'BLACK',
  eyeColor: 'BLUE',
  location: null,
});

@Component({
  imports: [FormsModule, DatePipe],
  selector: 'app-root',
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class App implements OnInit {
  readonly api = inject(Api);
  readonly countries = COUNTRIES;
  readonly colors = COLORS;
  readonly busy = signal(false);
  readonly error = signal('');
  readonly notice = signal('');
  readonly persons = signal<Person[]>([]);
  readonly loaded = signal(false);
  readonly nextOffset = signal<number | null>(null);
  readonly editor = signal(false);
  readonly deleting = signal<Person | null>(null);
  readonly results = signal<Record<string, number>>({});
  readonly filterFields = [
    { key: 'id', label: 'ID', type: 'number', min: 1 },
    { key: 'name', label: 'Имя', type: 'text' },
    { key: 'coordinatesX', label: 'Координата X', type: 'number', step: 'any' },
    { key: 'coordinatesY', label: 'Координата Y', type: 'number' },
    { key: 'creationDate', label: 'Дата создания', type: 'datetime-local' },
    { key: 'height', label: 'Рост', type: 'number', min: 1 },
    { key: 'birthday', label: 'Дата рождения', type: 'date' },
    { key: 'weight', label: 'Вес', type: 'number', min: 1 },
    { key: 'nationality', label: 'Национальность', type: 'select', options: COUNTRIES },
    { key: 'hairColor', label: 'Цвет волос', type: 'select', options: COLORS },
    { key: 'eyeColor', label: 'Цвет глаз', type: 'select', options: COLORS },
    { key: 'locationX', label: 'Место: X', type: 'number' },
    { key: 'locationY', label: 'Место: Y', type: 'number' },
    { key: 'locationName', label: 'Название места', type: 'text' },
  ];
  tab = 'persons';
  filters: Record<string, string | number> = {};
  sorts = [{ field: 'id', direction: 'asc' }];
  limit = 20;
  offset = 0;
  history: number[] = [];
  substring = '';
  personId: number | null = null;
  mode: 'list' | 'search' | 'single' | 'max' = 'list';
  private activeQuery: Query = {};
  editingId: number | null = null;
  draft = emptyPerson();
  withLocation = false;
  location = { x: 0, y: 0, name: '' };
  birthday = '';
  hairColor = 'BLACK';
  nationality = 'SPAIN';
  eyeColor = 'BLUE';

  ngOnInit(): void {
    void this.load();
  }

  async perform(action: () => Promise<void>): Promise<void> {
    if (this.busy()) return;
    this.busy.set(true);
    this.error.set('');
    this.notice.set('');
    try {
      await action();
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.busy.set(false);
    }
  }

  async load(mode: 'list' | 'search' | 'single' | 'max' = 'list'): Promise<void> {
    await this.perform(async () => {
      const query: Query = {};
      if (mode === 'list') {
        for (const [key, value] of Object.entries(this.filters)) {
          if (value !== '' && value !== null && value !== undefined) {
            query[key] = key === 'creationDate' ? new Date(value).toISOString() : value;
          }
        }
        query['sort'] = this.sorts.map((sort) => `${sort.field},${sort.direction}`);
      }
      if (mode === 'search') query['substring'] = this.substring.trim();
      const path =
        mode === 'single'
          ? `/persons/${this.personId}`
          : mode === 'max'
            ? '/persons/max-weight'
            : mode === 'search'
              ? '/persons/search-by-name'
              : '/persons';
      await this.fetchPage(path, query, 0, mode);
      this.activeQuery = query;
      this.history = [];
    });
  }

  private async fetchPage(
    path: string,
    query: Query,
    offset: number,
    mode = this.mode,
  ): Promise<void> {
    if (mode === 'single' || mode === 'max') {
      const person = await this.api.request<Person>('GET', path);
      this.persons.set([person]);
      this.nextOffset.set(null);
    } else {
      const page = await this.api.request<PersonPage>('GET', path, {
        ...query,
        limit: this.limit,
        offset,
      });
      this.persons.set(page.items);
      this.nextOffset.set(page.nextoffset);
    }
    this.mode = mode;
    this.offset = offset;
    this.loaded.set(true);
  }

  async paginate(next: boolean): Promise<void> {
    const target = next ? this.nextOffset() : this.history.at(-1);
    if (target === null || target === undefined) return;
    await this.perform(async () => {
      const previous = this.offset;
      await this.fetchPage(
        this.mode === 'search' ? '/persons/search-by-name' : '/persons',
        this.activeQuery,
        target,
      );
      if (next) this.history.push(previous);
      else this.history.pop();
    });
  }

  reset(): void {
    this.filters = {};
    this.sorts = [{ field: 'id', direction: 'asc' }];
    this.substring = '';
    void this.load();
  }

  async openEditor(person?: Person): Promise<void> {
    if (!person) {
      this.setDraft();
      return;
    }
    await this.perform(async () =>
      this.setDraft(await this.api.request<Person>('GET', `/persons/${person.id}`)),
    );
  }

  private setDraft(person?: Person): void {
    this.error.set('');
    this.notice.set('');
    this.editingId = person?.id ?? null;
    this.draft = person
      ? {
          name: person.name,
          coordinates: { ...person.coordinates },
          height: person.height,
          birthday: person.birthday,
          weight: person.weight,
          nationality: person.nationality,
          hairColor: person.hairColor,
          eyeColor: person.eyeColor,
          location: null,
        }
      : emptyPerson();
    this.withLocation = !!person?.location;
    this.location = {
      x: person?.location?.x ?? 0,
      y: person?.location?.y ?? 0,
      name: person?.location?.name ?? '',
    };
    this.editor.set(true);
  }

  async savePerson(): Promise<void> {
    await this.perform(async () => {
      const input: PersonInput = {
        ...this.draft,
        name: this.draft.name.trim(),
        birthday: this.draft.birthday || null,
        weight: this.draft.weight ?? null,
        location: this.withLocation
          ? { ...this.location, name: this.location.name.trim() || null }
          : null,
      };
      if (!input.name) throw new Error('Имя не должно состоять из пробелов.');
      const id = this.editingId;
      await this.api.request<Person>(
        id === null ? 'POST' : 'PUT',
        id === null ? '/persons' : `/persons/${id}`,
        {},
        input,
      );
      this.editor.set(false);
      this.results.set({});
      this.persons.set([]);
      this.loaded.set(false);
      this.notice.set(id === null ? 'Человек добавлен.' : 'Изменения сохранены.');
      // Сохранение завершилось; ошибка обновления списка не должна выглядеть как ошибка записи.
      try {
        await this.fetchPage('/persons', {}, 0, 'list');
        this.activeQuery = {};
        this.history = [];
      } catch (error) {
        this.error.set(`Данные сохранены. ${errorMessage(error)}`);
      }
    });
  }

  async deletePerson(): Promise<void> {
    const person = this.deleting();
    if (!person) return;
    await this.perform(async () => {
      await this.api.request<void>('DELETE', `/persons/${person.id}`);
      this.deleting.set(null);
      this.results.set({});
      this.persons.set(this.persons().filter((item) => item.id !== person.id));
      this.notice.set(
        `Запись «${person.name}» удалена. Обновите список для получения актуальной страницы.`,
      );
    });
  }

  async count(kind: 'birthday' | 'hair' | 'nationality'): Promise<void> {
    await this.perform(async () => {
      this.results.update((values) => {
        const copy = { ...values };
        delete copy[kind];
        return copy;
      });
      const path =
        kind === 'birthday'
          ? '/persons/count-by-birthday'
          : kind === 'hair'
            ? `/demography/hair-color/${this.hairColor}`
            : `/demography/nationality/${this.nationality}/eye-color/${this.eyeColor}`;
      const result = await this.api.request<CountResponse>(
        'GET',
        path,
        kind === 'birthday' ? { birthday: this.birthday } : {},
        undefined,
        kind !== 'birthday',
      );
      this.results.update((values) => ({ ...values, [kind]: result.count }));
    });
  }
}
